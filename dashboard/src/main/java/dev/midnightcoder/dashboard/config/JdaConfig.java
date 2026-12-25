package dev.midnightcoder.dashboard.config;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.togetherjava.tjbot.config.Config;

import java.io.IOException;
import java.nio.file.Path;

/**
 * @author Glabay | The Midnight Coder
 * @project TJ-Bot
 * @social Discord: Glabay
 * @website <a href="https://midnightcoder.dev">Midnight Coder</a>
 * @since 2026-12-03
 */
@Configuration
public class JdaConfig {
    @Bean
    public Config config(@Value("${tjbot.config-path:./config.json}") String configPath)
            throws IOException {
        return Config.load(Path.of(configPath));
    }

    @Bean
    public JDA jda(Config config) throws InterruptedException {
        JDA jda = JDABuilder.createDefault(config.getToken())
            .enableIntents(GatewayIntent.GUILD_MEMBERS, GatewayIntent.MESSAGE_CONTENT)
            .build();
        jda.awaitReady();
        return jda;
    }
}
