#!/usr/bin/env python3
"""Minimal, dependency-free Markdown -> standalone HTML renderer.

Handles the subset used by AUDIT.md: h1-h4, fenced code, pipe tables,
ordered/unordered lists, blockquotes, horizontal rules, links, bold,
italic and inline code.
"""
import html
import re
import sys

INLINE_CODE = re.compile(r"`([^`]+)`")


def inline(text: str) -> str:
    # Protect inline code spans from further processing.
    stash = []

    def keep(m):
        stash.append("<code>" + html.escape(m.group(1)) + "</code>")
        return f"\x00{len(stash) - 1}\x00"

    text = INLINE_CODE.sub(keep, text)
    text = html.escape(text)
    # Bold before italic so ** isn't eaten by *.
    text = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", text)
    text = re.sub(r"(?<!\*)\*([^*]+?)\*(?!\*)", r"<em>\1</em>", text)
    text = re.sub(r"\[([^\]]+)\]\(([^)]+)\)", r'<a href="\2">\1</a>', text)
    for i, span in enumerate(stash):
        text = text.replace(f"\x00{i}\x00", span)
    return text


def split_row(line: str):
    line = line.strip()
    if line.startswith("|"):
        line = line[1:]
    if line.endswith("|"):
        line = line[:-1]
    return [c.strip() for c in line.split("|")]


def is_divider(line: str) -> bool:
    cells = split_row(line)
    return bool(cells) and all(re.fullmatch(r":?-{2,}:?", c or "") for c in cells)


def render(md: str) -> str:
    lines = md.split("\n")
    out = []
    i = 0
    n = len(lines)

    while i < n:
        line = lines[i]

        # Fenced code block
        if line.lstrip().startswith("```"):
            lang = line.lstrip()[3:].strip()
            i += 1
            buf = []
            while i < n and not lines[i].lstrip().startswith("```"):
                buf.append(lines[i])
                i += 1
            i += 1  # closing fence
            cls = f' class="language-{html.escape(lang)}"' if lang else ""
            out.append(f"<pre><code{cls}>" + html.escape("\n".join(buf)) + "</code></pre>")
            continue

        # Table
        if "|" in line and i + 1 < n and is_divider(lines[i + 1]):
            header = split_row(line)
            i += 2
            rows = []
            while i < n and lines[i].strip().startswith("|"):
                rows.append(split_row(lines[i]))
                i += 1
            out.append("<table><thead><tr>")
            out.extend(f"<th>{inline(c)}</th>" for c in header)
            out.append("</tr></thead><tbody>")
            for r in rows:
                out.append("<tr>")
                out.extend(f"<td>{inline(c)}</td>" for c in r)
                out.append("</tr>")
            out.append("</tbody></table>")
            continue

        # Heading
        m = re.match(r"^(#{1,6})\s+(.*)$", line)
        if m:
            lvl = len(m.group(1))
            out.append(f"<h{lvl}>{inline(m.group(2))}</h{lvl}>")
            i += 1
            continue

        # Horizontal rule
        if re.fullmatch(r"\s*(-{3,}|\*{3,}|_{3,})\s*", line):
            out.append("<hr />")
            i += 1
            continue

        # Blockquote
        if line.lstrip().startswith(">"):
            buf = []
            while i < n and lines[i].lstrip().startswith(">"):
                buf.append(re.sub(r"^\s*>\s?", "", lines[i]))
                i += 1
            out.append("<blockquote>" + inline(" ".join(buf)) + "</blockquote>")
            continue

        # Lists (unordered / ordered), allowing indented continuation lines
        list_match = re.match(r"^(\s*)([-*+]|\d+[.)])\s+(.*)$", line)
        if list_match:
            ordered = list_match.group(2)[0].isdigit()
            tag = "ol" if ordered else "ul"
            items = []
            while i < n:
                m2 = re.match(r"^(\s*)([-*+]|\d+[.)])\s+(.*)$", lines[i])
                if m2:
                    items.append([m2.group(3)])
                    i += 1
                elif items and lines[i].strip() and lines[i].startswith((" ", "\t")):
                    items[-1].append(lines[i].strip())
                    i += 1
                elif items and not lines[i].strip():
                    # blank line: peek to see whether the list continues
                    if i + 1 < n and re.match(r"^\s*([-*+]|\d+[.)])\s+", lines[i + 1]):
                        i += 1
                        continue
                    break
                else:
                    break
            out.append(f"<{tag}>")
            for it in items:
                out.append("<li>" + inline(" ".join(it)) + "</li>")
            out.append(f"</{tag}>")
            continue

        # Blank line
        if not line.strip():
            i += 1
            continue

        # Paragraph: gather until blank / block start
        buf = [line]
        i += 1
        while i < n and lines[i].strip():
            nxt = lines[i]
            if (nxt.lstrip().startswith(("```", ">", "#"))
                    or re.match(r"^\s*([-*+]|\d+[.)])\s+", nxt)
                    or re.fullmatch(r"\s*(-{3,}|\*{3,}|_{3,})\s*", nxt)):
                break
            buf.append(nxt)
            i += 1
        out.append("<p>" + inline(" ".join(b.strip() for b in buf)) + "</p>")

    return "\n".join(out)


CSS = """
:root { color-scheme: light dark; }
* { box-sizing: border-box; }
body {
  margin: 0 auto; padding: 48px 32px 96px; max-width: 1040px;
  font: 16px/1.65 -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto,
        "Helvetica Neue", Arial, sans-serif;
  background: #fdfdfc; color: #1a1c22;
}
h1 { font-size: 2.1em; line-height: 1.2; margin: 0 0 .35em; letter-spacing: -.02em; }
h2 { font-size: 1.5em; margin: 2.2em 0 .6em; padding-bottom: .28em;
     border-bottom: 2px solid #e6e3dc; letter-spacing: -.01em; }
h3 { font-size: 1.18em; margin: 1.8em 0 .5em; }
h4 { font-size: 1.02em; margin: 1.5em 0 .4em; }
p, li { color: #23262e; }
strong { color: #111; }
a { color: #0b6e99; text-decoration-thickness: 1px; }
hr { border: 0; border-top: 1px solid #e2dfd8; margin: 2.5em 0; }
code {
  font-family: ui-monospace, SFMono-Regular, "SF Mono", Menlo, Consolas, monospace;
  font-size: .875em; background: #f3f1ec; padding: .14em .38em;
  border-radius: 4px; color: #7a2e0e;
}
pre {
  background: #17191f; color: #e8e6e1; padding: 16px 18px; border-radius: 8px;
  overflow-x: auto; line-height: 1.5; margin: 1.1em 0;
}
pre code { background: none; padding: 0; color: inherit; font-size: .84em; }
table { border-collapse: collapse; width: 100%; margin: 1.2em 0; font-size: .93em; }
th, td { border: 1px solid #e2dfd8; padding: 8px 11px; text-align: left; vertical-align: top; }
th { background: #f5f3ee; font-weight: 650; }
tbody tr:nth-child(even) { background: #fbfaf7; }
blockquote {
  margin: 1.2em 0; padding: .7em 1.1em; border-left: 4px solid #c9c2b4;
  background: #f7f5f0; color: #3a3d45; border-radius: 0 6px 6px 0;
}
blockquote code { background: #eae6dd; }
ul, ol { padding-left: 1.5em; }
li { margin: .32em 0; }
h1 + p strong { color: #333; }
@media print {
  body { max-width: none; padding: 0; font-size: 10.5pt; background: #fff; }
  pre { background: #f2f2f2; color: #111; border: 1px solid #ddd; }
  h2 { page-break-after: avoid; }
  table, pre, blockquote { page-break-inside: avoid; }
  a { color: #000; text-decoration: none; }
}
@media (prefers-color-scheme: dark) {
  body { background: #16181d; color: #dfe2e8; }
  h2 { border-bottom-color: #2e323b; }
  p, li { color: #c8ccd4; }
  strong { color: #fff; }
  a { color: #6fc4e8; }
  th, td { border-color: #2e323b; }
  th { background: #1e2128; }
  tbody tr:nth-child(even) { background: #1a1d23; }
  code { background: #23262e; color: #f0a882; }
  blockquote { background: #1c1f26; border-left-color: #3d434f; color: #c2c7d0; }
  hr { border-top-color: #2e323b; }
}
"""


def main():
    src, dst = sys.argv[1], sys.argv[2]
    md = open(src, encoding="utf-8").read()
    body = render(md)
    page = f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1" />
<title>LoreMaster Flex — Product &amp; Format Audit</title>
<style>{CSS}</style>
</head>
<body>
{body}
</body>
</html>
"""
    open(dst, "w", encoding="utf-8").write(page)
    print(f"wrote {dst} ({len(page)} bytes)")


if __name__ == "__main__":
    main()
