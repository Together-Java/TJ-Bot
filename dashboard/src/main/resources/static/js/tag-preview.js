document.addEventListener('DOMContentLoaded', () => {
    const contentInput = document.getElementById('tag-content');
    const tagIdInput = document.getElementById('tag-id');
    const previewContent = document.getElementById('tag-preview-content');
    const previewFooter = document.getElementById('tag-preview-footer');

    if (!contentInput || !previewContent || !previewFooter) {
        return;
    }

    const escapeHtml = (value) => value.replace(/[&<>"'\u0000]/g, (character) => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;',
        '\u0000': '&#0;'
    })[character]);

    const renderInline = (value) => {
        const tokens = [];
        const addToken = (html) => {
            const token = `\u0000TPT${tokens.length}END\u0000`;
            tokens.push([token, html]);
            return token;
        };
        const link = (label, destination) => {
            try {
                const url = new URL(destination);
                if (url.protocol !== 'http:' && url.protocol !== 'https:') {
                    return null;
                }
                return `<a href="${escapeHtml(url.href)}" target="_blank" rel="noopener noreferrer">${escapeHtml(label)}</a>`;
            } catch (_) {
                return null;
            }
        };

        let text = value.replace(/`([^`\n]+)`/g, (_, code) =>
            addToken(`<code>${escapeHtml(code)}</code>`));

        text = text.replace(/\[([^\]\n]+)]\((https?:\/\/[^\s)]+)\)/gi,
            (match, label, destination) => {
                const html = link(label, destination);
                return html ? addToken(html) : match;
            });
        text = text.replace(/https?:\/\/[^\s<]+/gi, (destination) => {
            const trailingPunctuation = destination.match(/[.,!?;:]+$/)?.[0] ?? '';
            const cleanDestination = destination.slice(0, destination.length - trailingPunctuation.length);
            const html = link(cleanDestination, cleanDestination);
            return (html ? addToken(html) : cleanDestination) + trailingPunctuation;
        });

        text = escapeHtml(text)
            .replace(/\*\*([^*\n]+)\*\*/g, '<strong>$1</strong>')
            .replace(/__([^_\n]+)__/g, '<u>$1</u>')
            .replace(/~~([^~\n]+)~~/g, '<s>$1</s>')
            .replace(/\|\|([^|\n]+)\|\|/g,
                '<span class="discord-spoiler" role="button" tabindex="0" aria-label="Spoiler" aria-pressed="false">$1</span>')
            .replace(/\*([^*\n]+)\*/g, '<em>$1</em>')
            .replace(/(^|[^\w])_([^_\n]+)_(?![\w])/gm, '$1<em>$2</em>')
            .replace(/\n/g, '<br>');

        for (const [token, html] of tokens) {
            text = text.replace(escapeHtml(token), html);
        }
        return text;
    };

    const renderMarkdown = (value) => {
        const lines = value.replace(/\r\n?/g, '\n').split('\n');
        const blocks = [];
        let index = 0;
        const isBlockStart = (line) => /^```/.test(line)
            || /^#{1,3}\s+/.test(line)
            || /^>\s?/.test(line)
            || /^(?:[-*+]\s+|\d+\.\s+)/.test(line);

        while (index < lines.length) {
            const line = lines[index];
            if (!line.trim()) {
                index++;
                continue;
            }

            if (/^```/.test(line)) {
                const code = [];
                index++;
                while (index < lines.length && !/^```/.test(lines[index])) {
                    code.push(lines[index++]);
                }
                if (index < lines.length) {
                    index++;
                }
                blocks.push(`<pre><code>${escapeHtml(code.join('\n'))}</code></pre>`);
                continue;
            }

            const heading = line.match(/^(#{1,3})\s+(.+)$/);
            if (heading) {
                const level = heading[1].length;
                blocks.push(`<h${level}>${renderInline(heading[2])}</h${level}>`);
                index++;
                continue;
            }

            if (/^>\s?/.test(line)) {
                const quote = [];
                while (index < lines.length && /^>\s?/.test(lines[index])) {
                    quote.push(lines[index++].replace(/^>\s?/, ''));
                }
                blocks.push(`<blockquote>${renderInline(quote.join('\n'))}</blockquote>`);
                continue;
            }

            const listItem = line.match(/^(?:([-*+])|(\d+)\.)\s+(.+)$/);
            if (listItem) {
                const ordered = listItem[2] !== undefined;
                const items = [];
                while (index < lines.length) {
                    const item = lines[index].match(/^(?:([-*+])|(\d+)\.)\s+(.+)$/);
                    if (!item || (item[2] !== undefined) !== ordered) {
                        break;
                    }
                    items.push(`<li>${renderInline(item[3])}</li>`);
                    index++;
                }
                const tag = ordered ? 'ol' : 'ul';
                blocks.push(`<${tag}>${items.join('')}</${tag}>`);
                continue;
            }

            const paragraph = [line];
            index++;
            while (index < lines.length && lines[index].trim() && !isBlockStart(lines[index])) {
                paragraph.push(lines[index++]);
            }
            blocks.push(`<p>${renderInline(paragraph.join('\n'))}</p>`);
        }

        return blocks.join('');
    };

    const updatePreview = () => {
        const content = contentInput.value;
        previewContent.classList.toggle('is-empty', !content.trim());
        previewContent.innerHTML = content.trim()
            ? renderMarkdown(content)
            : 'Your tag content will appear here.';

        const tagId = tagIdInput?.value.trim() || 'tag-id';
        previewFooter.textContent = `Discord user • used /tag ${tagId}`;

        const time = new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
        document.querySelectorAll('[data-preview-time]').forEach((element) => {
            element.textContent = time;
        });
    };

    contentInput.addEventListener('input', updatePreview);
    tagIdInput?.addEventListener('input', updatePreview);
    previewContent.addEventListener('click', (event) => {
        const spoiler = event.target.closest('.discord-spoiler');
        if (spoiler) {
            const revealed = spoiler.classList.toggle('is-revealed');
            spoiler.setAttribute('aria-pressed', String(revealed));
        }
    });
    previewContent.addEventListener('keydown', (event) => {
        if ((event.key === 'Enter' || event.key === ' ') && event.target.matches('.discord-spoiler')) {
            event.preventDefault();
            event.target.click();
        }
    });

    updatePreview();
});