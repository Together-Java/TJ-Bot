package org.togetherjava.tjbot.features.help;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.SelfUser;
import net.dv8tion.jda.api.entities.channel.attribute.IThreadContainer;
import net.dv8tion.jda.api.entities.channel.concrete.ForumChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.forums.ForumTag;
import net.dv8tion.jda.api.entities.channel.forums.ForumTagSnowflake;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.internal.requests.CompletedRestAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.togetherjava.tjbot.config.Config;
import org.togetherjava.tjbot.config.HelpSystemConfig;
import org.togetherjava.tjbot.db.Database;
import org.togetherjava.tjbot.db.generated.tables.HelpThreads;
import org.togetherjava.tjbot.db.generated.tables.records.HelpThreadsRecord;
import org.togetherjava.tjbot.features.chatgpt.ChatGptCommand;
import org.togetherjava.tjbot.features.chatgpt.ChatGptModel;
import org.togetherjava.tjbot.features.chatgpt.ChatGptService;
import org.togetherjava.tjbot.features.componentids.ComponentIdInteractor;
import org.togetherjava.tjbot.features.utils.AmbientColors;
import org.togetherjava.tjbot.features.utils.Guilds;
import org.togetherjava.tjbot.features.utils.LinkDetection;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.StringJoiner;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.togetherjava.tjbot.features.utils.MessageUtils.mentionGuildSlashCommand;

/**
 * Helper class offering certain methods used by the help system.
 */
public final class HelpSystemHelper {
    private static final Logger logger = LoggerFactory.getLogger(HelpSystemHelper.class);
    private static final ChatGptModel CHAT_GPT_MODEL = ChatGptModel.FAST;
    private static final String BROKEN_LINK_NOTE = "(link broken)";

    private final Predicate<String> isTagManageRole;
    private final Predicate<String> isHelpForumName;
    private final String helpForumPattern;
    /**
     * Compares categories by how common they are, ascending. I.e., the most uncommon or specific
     * category comes first.
     */
    private final Comparator<ForumTag> byCategoryCommonnessAsc;
    private final Set<String> categories;
    private final Set<String> threadActivityTagNames;
    private final String categoryRoleSuffix;

    private final Database database;
    private final ChatGptService chatGptService;
    private final Function<String, CompletableFuture<String>> brokenLinkReplacer;
    private static final int MAX_QUESTION_LENGTH = 200;
    private static final int MIN_QUESTION_LENGTH = 10;
    private static final String CHATGPT_FAILURE_MESSAGE =
            "You can use %s to ask ChatGPT about your question while you wait for a human to respond.";
    private static final int LINK_CHECK_TIMEOUT_SECONDS = 10;


    /**
     * Creates a new instance.
     *
     * @param config the config to use
     * @param database the database to store help thread metadata in
     * @param chatGptService the service used to ask ChatGPT questions via the API.
     */
    public HelpSystemHelper(Config config, Database database, ChatGptService chatGptService) {
        this(config, database, chatGptService,
                answer -> LinkDetection.markBrokenLinks(answer, BROKEN_LINK_NOTE));
    }

    HelpSystemHelper(Config config, Database database, ChatGptService chatGptService,
            Function<String, CompletableFuture<String>> brokenLinkReplacer) {
        HelpSystemConfig helpConfig = config.getHelpSystem();
        this.database = database;
        this.chatGptService = chatGptService;
        this.brokenLinkReplacer = brokenLinkReplacer;

        isTagManageRole = Pattern.compile(config.getTagManageRolePattern()).asMatchPredicate();
        helpForumPattern = helpConfig.getHelpForumPattern();
        isHelpForumName = Pattern.compile(helpForumPattern).asMatchPredicate();

        List<String> categoriesList = helpConfig.getCategories();
        categories = categoriesList.stream()
            .map(String::strip)
            .map(String::toLowerCase)
            .collect(Collectors.toSet());
        categoryRoleSuffix = helpConfig.getCategoryRoleSuffix();

        Map<String, Integer> categoryToCommonDesc = IntStream.range(0, categoriesList.size())
            .boxed()
            .collect(Collectors.toMap(categoriesList::get, Function.identity()));
        byCategoryCommonnessAsc = Comparator
            .<ForumTag>comparingInt(
                    tag -> categoryToCommonDesc.getOrDefault(tag.getName(), categories.size()))
            .reversed();

        threadActivityTagNames = Arrays.stream(ThreadActivity.values())
            .map(ThreadActivity::getTagName)
            .collect(Collectors.toSet());
    }

    /**
     * Determine between the title of the thread and the first message which to send to the AI. It
     * uses a simple heuristic of length to determine if enough context exists in a question. If the
     * title is used, it must also include a question mark since the title is often used more as an
     * indicator of topic versus a question.
     *
     * @param originalQuestion The first message of the thread which originates from the question
     *        asker.
     * @param threadChannel The thread in which the question was asked.
     * @return An answer for the user from the AI service or a message indicating either an error or
     *         why the message wasn't used.
     */
    RestAction<Message> constructChatGptAttempt(ThreadChannel threadChannel,
            String originalQuestion, ComponentIdInteractor componentIdInteractor) {
        Optional<String> questionOptional = prepareChatGptQuestion(threadChannel, originalQuestion);
        Optional<String> chatGptAnswer;

        if (questionOptional.isEmpty()) {
            return useChatGptFallbackMessage(threadChannel);
        }
        String question = questionOptional.get();

        ForumTag defaultTag = threadChannel.getAppliedTags().getFirst();
        ForumTag matchingTag = getCategoryTagOfChannel(threadChannel).orElse(defaultTag);

        String context =
                "Category %s on a Java Q&A discord server. You may use markdown syntax for the response"
                    .formatted(matchingTag.getName());
        chatGptAnswer = chatGptService.ask(question, context, CHAT_GPT_MODEL);

        if (chatGptAnswer.isEmpty()) {
            return useChatGptFallbackMessage(threadChannel);
        }

        AtomicReference<String> messageId = new AtomicReference<>("");
        RestAction<Message> post =
                mentionGuildSlashCommand(threadChannel.getGuild(), ChatGptCommand.COMMAND_NAME)
                    .map("""
                            Here is an AI assisted attempt to answer your question 🤖. Maybe it helps! \
                            In any case, a human is on the way 👍. To continue talking to the AI, you can use \
                            %s.
                            """::formatted)
                    .flatMap(threadChannel::sendMessage)
                    .onSuccess(message -> messageId.set(message.getId()));

        String answer = chatGptAnswer.orElseThrow();
        SelfUser selfUser = threadChannel.getJDA().getSelfUser();

        int responseCharLimit = MessageEmbed.DESCRIPTION_MAX_LENGTH;
        if (answer.length() > responseCharLimit) {
            answer = answer.substring(0, responseCharLimit);
        }

        MessageEmbed responseEmbed =
                generateGptResponseEmbed(answer, selfUser, originalQuestion, CHAT_GPT_MODEL);
        return post.flatMap(_ -> threadChannel.sendMessageEmbeds(responseEmbed)
            .addActionRow(generateDismissButton(componentIdInteractor, messageId.get())));
    }

    /**
     * Generates a MessageEmbed for a response using AI.
     *
     * @param answer The response text generated by AI.
     * @param selfUser The SelfUser representing the bot.
     * @param title The title for the MessageEmbed
     * @param model The AI model that was used for the foot notes
     * @return A MessageEmbed that contains response generated by AI.
     */
    public MessageEmbed generateGptResponseEmbed(String answer, SelfUser selfUser, String title,
            ChatGptModel model) {
        String responseByGptFooter = "- AI generated response using %s model".formatted(model);
        String sanitizedAnswer = sanitizeBrokenLinks(answer);

        String capitalizedTitle = Character.toUpperCase(title.charAt(0)) + title.substring(1);

        // Clamp the title because Discord rejects title over a hard length limit
        int embedTitleLimit = MessageEmbed.TITLE_MAX_LENGTH;
        String titleForEmbed = capitalizedTitle.length() > embedTitleLimit
                ? capitalizedTitle.substring(0, embedTitleLimit)
                : capitalizedTitle;

        return new EmbedBuilder()
            .setAuthor(selfUser.getName(), null, selfUser.getEffectiveAvatarUrl())
            .setTitle(titleForEmbed)
            .setDescription(sanitizedAnswer)
            .setColor(AmbientColors.HELP_CHAT_GPT_RESPONSE)
            .setFooter(responseByGptFooter)
            .build();
    }

    private String sanitizeBrokenLinks(String answer) {
        try {
            return brokenLinkReplacer.apply(answer)
                .orTimeout(LINK_CHECK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .join();
        } catch (RuntimeException runtimeException) {
            logger.debug("Failed to replace broken links in ChatGPT response", runtimeException);
            return answer;
        }
    }

    private Button generateDismissButton(ComponentIdInteractor componentIdInteractor, String id) {
        String buttonId = componentIdInteractor.generateComponentId(id);
        return Button.danger(buttonId, "Dismiss");
    }

    private Optional<String> prepareChatGptQuestion(ThreadChannel threadChannel,
            String originalQuestion) {
        StringJoiner question = new StringJoiner(" - ");

        String questionTitle = threadChannel.getName();
        question.add(questionTitle);
        question.add(originalQuestion.substring(0,
                Math.min(originalQuestion.length(), MAX_QUESTION_LENGTH)));

        // Not enough content for meaningful responses
        if (question.length() < MIN_QUESTION_LENGTH) {
            return Optional.empty();
        }

        question.add(
                "Additionally to answering the question, provide 3 useful links (as markdown list) from reliable websites on the topic. Write \"Useful links:\" as title for this list.");
        return Optional.of(question.toString());
    }

    private RestAction<Message> useChatGptFallbackMessage(ThreadChannel threadChannel) {
        return mentionGuildSlashCommand(threadChannel.getGuild(), ChatGptCommand.COMMAND_NAME)
            .map(CHATGPT_FAILURE_MESSAGE::formatted)
            .flatMap(threadChannel::sendMessage);
    }

    void writeHelpThreadToDatabase(long authorId, ThreadChannel threadChannel) {
        Instant createdAt = threadChannel.getTimeCreated().toInstant();

        String appliedTags = threadChannel.getAppliedTags()
            .stream()
            .filter(this::shouldIgnoreTag)
            .map(ForumTag::getName)
            .collect(Collectors.joining(","));

        database.write(content -> {
            HelpThreadsRecord helpThreadsRecord = content.newRecord(HelpThreads.HELP_THREADS)
                .setAuthorId(authorId)
                .setChannelId(threadChannel.getIdLong())
                .setCreatedAt(createdAt)
                .setTags(appliedTags)
                .setTicketStatus(TicketStatus.ACTIVE.val);
            if (helpThreadsRecord.update() == 0) {
                helpThreadsRecord.insert();
            }
        });
    }

    Optional<Role> handleFindRoleForCategory(String category, Guild guild) {
        String roleName = category + categoryRoleSuffix;
        Optional<Role> maybeHelperRole = guild.getRolesByName(roleName, true).stream().findAny();

        if (maybeHelperRole.isEmpty()) {
            logger.warn("Unable to find the helper role '{}'.", roleName);
        }

        return maybeHelperRole;
    }

    RestAction<Void> renameChannel(GuildChannel channel, String title) {
        String currentTitle = channel.getName();
        if (title.equals(currentTitle)) {
            // Do not stress rate limits if no actual change is done
            return new CompletedRestAction<>(channel.getJDA(), null);
        }

        return channel.getManager().setName(title);
    }

    Optional<ForumTag> getCategoryTagOfChannel(ThreadChannel channel) {
        return getFirstMatchingTagOfChannel(categories, channel);
    }

    Optional<ForumTag> getActivityTagOfChannel(ThreadChannel channel) {
        return getFirstMatchingTagOfChannel(threadActivityTagNames, channel);
    }

    private Optional<ForumTag> getFirstMatchingTagOfChannel(Set<String> tagNamesToMatch,
            ThreadChannel channel) {
        return channel.getAppliedTags()
            .stream()
            .filter(tag -> tagNamesToMatch.contains(tag.getName().toLowerCase()))
            .min(byCategoryCommonnessAsc);
    }

    RestAction<Void> changeChannelCategory(ThreadChannel channel, String category) {
        return changeMatchingTagOfChannel(category, categories, channel);
    }

    RestAction<Void> changeChannelActivity(ThreadChannel channel, ThreadActivity activity) {
        return changeMatchingTagOfChannel(activity.getTagName(), threadActivityTagNames, channel);
    }

    private RestAction<Void> changeMatchingTagOfChannel(String tagName, Set<String> tagNamesToMatch,
            ThreadChannel channel) {
        List<ForumTag> tags = new ArrayList<>(channel.getAppliedTags());

        Optional<ForumTag> currentTag = getFirstMatchingTagOfChannel(tagNamesToMatch, channel);
        if (currentTag.isPresent()) {
            if (currentTag.orElseThrow().getName().equals(tagName)) {
                // Do not stress rate limits if no actual change is done
                return new CompletedRestAction<>(channel.getJDA(), null);
            }

            tags.remove(currentTag.orElseThrow());
        }

        ForumTag nextTag = requireTag(tagName, channel.getParentChannel().asForumChannel());
        // In case the tag was already there, but not in front, we first remove it
        tags.remove(nextTag);

        if (tags.size() >= ForumChannel.MAX_POST_TAGS) {
            // If still at max size, remove last to make place for the new tag.
            // The last tag is the least important.
            // NOTE In practice, this can happen if the user selected 5 categories and
            // the bot then tries to add the activity tag
            tags.remove(tags.size() - 1);
        }

        Collection<ForumTag> nextTags = new ArrayList<>(tags.size());
        // Tag should be in front, to take priority over others
        nextTags.add(nextTag);
        nextTags.addAll(tags);

        List<ForumTagSnowflake> tagSnowflakes =
                nextTags.stream().map(ForumTag::getIdLong).map(ForumTagSnowflake::fromId).toList();
        return channel.getManager().setAppliedTags(tagSnowflakes);
    }

    private static ForumTag requireTag(String tagName, ForumChannel forumChannel) {
        List<ForumTag> matchingTags = forumChannel.getAvailableTagsByName(tagName, false);
        if (matchingTags.isEmpty()) {
            throw new IllegalStateException("The forum %s in guild %s is missing the tag %s."
                .formatted(forumChannel.getName(), forumChannel.getGuild().getName(), tagName));
        }

        return matchingTags.getFirst();
    }

    boolean hasTagManageRole(Member member) {
        return Guilds.hasMemberRole(member, isTagManageRole);
    }

    boolean isHelpForumName(String channelName) {
        return isHelpForumName.test(channelName);
    }

    String getHelpForumPattern() {
        return helpForumPattern;
    }

    Optional<ForumChannel> handleRequireHelpForum(Guild guild,
            Consumer<? super String> consumeChannelPatternIfNotFound) {
        Predicate<String> isChannelName = this::isHelpForumName;
        String channelPattern = getHelpForumPattern();

        Optional<ForumChannel> maybeChannel = Guilds.findForumChannel(guild, isChannelName);
        if (maybeChannel.isEmpty()) {
            consumeChannelPatternIfNotFound.accept(channelPattern);
        }

        return maybeChannel;
    }

    List<ThreadChannel> getActiveThreadsIn(IThreadContainer channel) {
        return channel.getThreadChannels()
            .stream()
            .filter(Predicate.not(ThreadChannel::isArchived))
            .toList();
    }

    enum ThreadActivity {
        LOW("Nobody helped yet"),
        MEDIUM("Needs attention"),
        HIGH("Active");

        private final String tagName;

        ThreadActivity(String tagName) {
            this.tagName = tagName;
        }

        public String getTagName() {
            return tagName;
        }
    }

    enum TicketStatus {
        ARCHIVED(0),
        ACTIVE(1);

        final int val;

        TicketStatus(int val) {
            this.val = val;
        }
    }

    Optional<Long> getAuthorByHelpThreadId(final long channelId) {

        logger.debug("Looking for thread-record using channel ID: {}", channelId);

        return database.read(context -> context.select(HelpThreads.HELP_THREADS.AUTHOR_ID)
            .from(HelpThreads.HELP_THREADS)
            .where(HelpThreads.HELP_THREADS.CHANNEL_ID.eq(channelId))
            .fetchOptional(HelpThreads.HELP_THREADS.AUTHOR_ID));
    }


    /**
     * will be used to filter a tag based on categories config
     * 
     * @param tag applied tag
     * @return boolean result whether to ignore this tag or not
     */
    boolean shouldIgnoreTag(ForumTag tag) {
        return this.categories.contains(tag.getName().toLowerCase());
    }
}
