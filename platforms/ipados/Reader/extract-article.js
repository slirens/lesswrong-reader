() => {
    const blocks = [];
    const blockSelector = 'h2,h3,h4,h5,h6,p,li,blockquote,pre,figcaption,td,th,summary';
    const ignored = 'script,style,iframe,noscript,template,button,nav,[hidden],.CommentsList-root,.CommentFrame-root';
    const cleanedText = (node) => {
        const clone = node.cloneNode(true);
        clone.querySelectorAll(ignored).forEach((element) => element.remove());
        clone.querySelectorAll('br').forEach((element) => element.replaceWith('\n'));
        return clone.textContent.trim();
    };
    const normal = (value) => value.replace(/\s+/g, ' ').trim();
    const title = normal(document.querySelector('.PostsPageTitle-root,[itemprop="headline"]')?.textContent ||
        document.querySelector('meta[property="og:title"]')?.content || document.querySelector('h1')?.textContent || '');
    const author = normal(document.querySelector('.PostsAuthors-root,.LWPostsPageHeader-authors,[rel="author"],[itemprop="author"]')?.textContent ||
        document.querySelector('meta[name="author"]')?.content || '');
    const selectors = ['.PostsPage-postContent', '.PostBody-postContent', '.PostBody-root .ContentStyles-content',
        '.PostsPagePostContent-root', '.PostBody-root', '[itemprop="articleBody"]', 'article .post-content', 'article'];
    for (const selector of selectors) {
        const body = document.querySelector(selector);
        if (!body || body.textContent.length < 12) continue;
        let totalLength = 0;
        for (const element of body.querySelectorAll(blockSelector)) {
            if (element.closest(ignored) || element.parentElement?.closest('pre')) continue;
            const isCode = element.matches('pre');
            if (!isCode && element.querySelector(blockSelector)) continue;
            const kind = isCode ? 'code' : /^H[2-6]$/.test(element.tagName) ? 'heading' : 'paragraph';
            let content = cleanedText(element);
            if (!isCode) content = normal(content);
            totalLength += content.length;
            if (totalLength > 300000) return null;
            while (content) {
                let end = Math.min(2400, content.length);
                if (end < content.length) {
                    const earlierSpace = content.lastIndexOf(' ', end);
                    if (earlierSpace > end / 2) end = earlierSpace;
                    if (/[\uD800-\uDBFF]/.test(content[end - 1])) end--;
                }
                blocks.push({ id: blocks.length + 1, kind, text: content.slice(0, end).trim() });
                if (blocks.length > 600) return null;
                content = content.slice(end).trimStart();
            }
        }
        if (blocks.length) break;
    }
    if (!title || !blocks.length) return null;
    return JSON.stringify({ title: title.slice(0, 1000), author: author.slice(0, 400), blocks });
}
