function renderInline(text) {
  const markdownToken = /(\*\*[^*]+\*\*|__[^_]+__|`[^`]+`)/g;

  return text.split(markdownToken).map((token, index) => {
    if (
      (token.startsWith("**") && token.endsWith("**")) ||
      (token.startsWith("__") && token.endsWith("__"))
    ) {
      return <strong key={index}>{token.slice(2, -2)}</strong>;
    }

    if (token.startsWith("`") && token.endsWith("`")) {
      return <code className="markdown-inline-code" key={index}>{token.slice(1, -1)}</code>;
    }

    return token;
  });
}

function parseBlocks(markdown) {
  const lines = String(markdown ?? "").replace(/\r\n?/g, "\n").split("\n");
  const blocks = [];
  let paragraph = [];
  let list = null;
  let lineIndex = 0;

  const flushParagraph = () => {
    if (paragraph.length > 0) {
      blocks.push({ type: "paragraph", text: paragraph.join(" ") });
      paragraph = [];
    }
  };

  const flushList = () => {
    if (list) {
      blocks.push(list);
      list = null;
    }
  };

  while (lineIndex < lines.length) {
    const line = lines[lineIndex];
    const fence = line.match(/^```(?:[\w-]+)?\s*$/);

    if (fence) {
      flushParagraph();
      flushList();
      lineIndex += 1;
      const codeLines = [];
      while (
        lineIndex < lines.length &&
        !/^```\s*$/.test(lines[lineIndex])
      ) {
        codeLines.push(lines[lineIndex]);
        lineIndex += 1;
      }
      if (lineIndex < lines.length) lineIndex += 1;
      blocks.push({ type: "code", text: codeLines.join("\n") });
      continue;
    }

    if (!line.trim()) {
      flushParagraph();
      flushList();
      lineIndex += 1;
      continue;
    }

    const heading = line.match(/^(#{1,6})\s+(.+?)\s*#*\s*$/);
    if (heading) {
      flushParagraph();
      flushList();
      blocks.push({
        type: "heading",
        level: heading[1].length,
        text: heading[2],
      });
      lineIndex += 1;
      continue;
    }

    const listItem = line.match(/^\s*(?:([-*+])\s+|(\d+)\.\s+)(.+)$/);
    if (listItem) {
      flushParagraph();
      const ordered = Boolean(listItem[2]);
      if (!list || list.ordered !== ordered) {
        flushList();
        list = { type: "list", ordered, items: [] };
      }
      list.items.push(listItem[3]);
      lineIndex += 1;
      continue;
    }

    flushList();
    paragraph.push(line.trim());
    lineIndex += 1;
  }

  flushParagraph();
  flushList();
  return blocks;
}

function MarkdownContent({ children }) {
  const blocks = parseBlocks(children);

  return (
    <div className="markdown-content">
      {blocks.map((block, index) => {
        if (block.type === "heading") {
          const Heading = `h${Math.min(block.level + 2, 6)}`;
          return <Heading key={index}>{renderInline(block.text)}</Heading>;
        }

        if (block.type === "list") {
          const List = block.ordered ? "ol" : "ul";
          return (
            <List key={index}>
              {block.items.map((item, itemIndex) => (
                <li key={itemIndex}>{renderInline(item)}</li>
              ))}
            </List>
          );
        }

        if (block.type === "code") {
          return (
            <pre key={index}>
              <code>{block.text}</code>
            </pre>
          );
        }

        return <p key={index}>{renderInline(block.text)}</p>;
      })}
    </div>
  );
}

export default MarkdownContent;
