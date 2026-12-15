/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

const escapeHtml = (value: string) => value
  .replace(/&/g, '&amp;')
  .replace(/</g, '&lt;')
  .replace(/>/g, '&gt;')
  .replace(/"/g, '&quot;')
  .replace(/'/g, '&#39;');

const isEscaped = (value: string, index: number) => {
  let slashCount = 0;
  for (let cursor = index - 1; cursor >= 0 && value[cursor] === '\\'; cursor -= 1) slashCount += 1;
  return slashCount % 2 === 1;
};

const findUnescaped = (value: string, needle: string, start: number) => {
  let index = value.indexOf(needle, start);
  while (index >= 0 && isEscaped(value, index)) index = value.indexOf(needle, index + needle.length);
  return index;
};

const safeUrl = (value: string) => {
  const url = value.trim();
  if (/\s|[\u0000-\u001f\u007f]/.test(url)) return null;
  if (/^https?:\/\//i.test(url)) return url;
  if ((url.startsWith('/') && !url.startsWith('//'))
    || url.startsWith('./')
    || url.startsWith('../')
    || url.startsWith('?')
    || url.startsWith('#')) {
    return url;
  }
  return null;
};

const renderInline = (value: string, depth = 0): string => {
  if (depth > 12) return escapeHtml(value);

  let result = '';
  let textStart = 0;
  const flushText = (end: number) => {
    if (end > textStart) result += escapeHtml(value.slice(textStart, end));
  };
  const appendDelimited = (marker: string, tag: string, index: number) => {
    const close = findUnescaped(value, marker, index + marker.length);
    if (close <= index + marker.length) return false;
    flushText(index);
    result += `<${tag}>${renderInline(value.slice(index + marker.length, close), depth + 1)}</${tag}>`;
    textStart = close + marker.length;
    return true;
  };

  let index = 0;
  while (index < value.length) {
    const character = value[index];
    if (character === '`') {
      let runLength = 1;
      while (value[index + runLength] === '`') runLength += 1;
      const marker = '`'.repeat(runLength);
      const close = findUnescaped(value, marker, index + runLength);
      if (close >= 0) {
        flushText(index);
        const code = value.slice(index + runLength, close).replace(/\s*\n\s*/g, ' ');
        result += `<code>${escapeHtml(code)}</code>`;
        index = close + runLength;
        textStart = index;
        continue;
      }
      index += runLength;
      continue;
    }

    if (value.startsWith('![', index)) {
      const labelEnd = findUnescaped(value, ']', index + 2);
      if (labelEnd >= 0 && value[labelEnd + 1] === '(') {
        const urlEnd = findUnescaped(value, ')', labelEnd + 2);
        const url = urlEnd >= 0 ? safeUrl(value.slice(labelEnd + 2, urlEnd)) : null;
        if (url) {
          flushText(index);
          const alt = value.slice(index + 2, labelEnd);
          result += `<img src="${escapeHtml(url)}" alt="${escapeHtml(alt)}" loading="lazy" decoding="async">`;
          index = urlEnd + 1;
          textStart = index;
          continue;
        }
      }
    }

    if (character === '[') {
      const labelEnd = findUnescaped(value, ']', index + 1);
      if (labelEnd >= 0 && value[labelEnd + 1] === '(') {
        const urlEnd = findUnescaped(value, ')', labelEnd + 2);
        const url = urlEnd >= 0 ? safeUrl(value.slice(labelEnd + 2, urlEnd)) : null;
        if (url) {
          flushText(index);
          const label = value.slice(index + 1, labelEnd);
          result += `<a href="${escapeHtml(url)}" target="_blank" rel="noopener noreferrer">${renderInline(label, depth + 1)}</a>`;
          index = urlEnd + 1;
          textStart = index;
          continue;
        }
      }
    }

    if (value.startsWith('~~', index) && appendDelimited('~~', 'del', index)) {
      index = textStart;
      continue;
    }
    if (value.startsWith('**', index) && appendDelimited('**', 'strong', index)) {
      index = textStart;
      continue;
    }
    if (value.startsWith('__', index) && appendDelimited('__', 'strong', index)) {
      index = textStart;
      continue;
    }
    if (character === '*' && appendDelimited('*', 'em', index)) {
      index = textStart;
      continue;
    }
    if (character === '_' && appendDelimited('_', 'em', index)) {
      index = textStart;
      continue;
    }

    const autolink = character === '<' ? /^<(https?:\/\/[^\s<>]+)>/i.exec(value.slice(index)) : null;
    if (autolink) {
      flushText(index);
      const url = safeUrl(autolink[1]);
      result += url
        ? `<a href="${escapeHtml(url)}" target="_blank" rel="noopener noreferrer">${escapeHtml(url)}</a>`
        : escapeHtml(autolink[0]);
      index += autolink[0].length;
      textStart = index;
      continue;
    }

    if (character === '\\' && index + 1 < value.length && /[*_~`\\[\]()|]/.test(value[index + 1])) {
      flushText(index);
      result += escapeHtml(value[index + 1]);
      index += 2;
      textStart = index;
      continue;
    }
    index += 1;
  }
  flushText(value.length);
  return result;
};

const leadingIndent = (line: string) => ( /^(\s*)/.exec(line)?.[1] ?? '').replace(/\t/g, '    ').length;

const stripIndent = (line: string, amount: number) => {
  let remaining = amount;
  let index = 0;
  while (index < line.length && remaining > 0) {
    if (line[index] === ' ') remaining -= 1;
    else if (line[index] === '\t') remaining -= 4;
    else break;
    index += 1;
  }
  return line.slice(index);
};

interface ListMarker {
  indent: number;
  type: 'ul' | 'ol';
  content: string;
  number?: number;
}

const parseListMarker = (line: string): ListMarker | null => {
  const match = /^(\s*)([-+*•]|(\d+)[.)])[ \t]+(.*)$/.exec(line);
  if (!match) return null;
  if (!match[3]) return { indent: leadingIndent(line), type: 'ul', content: match[4] };
  return { indent: leadingIndent(line), type: 'ol', content: match[4], number: Number(match[3]) || 1 };
};

const parseTask = (content: string) => {
  const match = /^\[([ xX])\][ \t]+(.*)$/.exec(content);
  return match
    ? { content: match[2], checked: match[1].toLowerCase() === 'x', task: true }
    : { content, checked: false, task: false };
};

const tableCells = (line: string) => {
  let value = line.trim();
  if (value.startsWith('|')) value = value.slice(1);
  if (value.endsWith('|') && !isEscaped(value, value.length - 1)) value = value.slice(0, -1);
  const cells: string[] = [];
  let cell = '';
  for (let index = 0; index < value.length; index += 1) {
    if (value[index] === '\\' && value[index + 1] === '|') {
      cell += '|';
      index += 1;
    } else if (value[index] === '|') {
      cells.push(cell.trim());
      cell = '';
    } else cell += value[index];
  }
  cells.push(cell.trim());
  return cells;
};

const isTableSeparator = (line: string) => {
  const cells = tableCells(line);
  return cells.length > 0 && cells.every((cell) => /^:?-{3,}:?$/.test(cell));
};

const parseFence = (line: string) => {
  const match = /^ {0,3}(`{3,}|~{3,})(.*)$/.exec(line);
  return match ? { marker: match[1], info: match[2].trim() } : null;
};

const closesFence = (line: string, opening: string) => {
  const match = /^ {0,3}(`{3,}|~{3,})\s*$/.exec(line);
  return Boolean(match && match[1][0] === opening[0] && match[1].length >= opening.length);
};

const languageClass = (info: string) => {
  const language = info.split(/[ \t]/, 1)[0] ?? '';
  return /^[A-Za-z0-9_-]+$/.test(language) ? ` class="language-${language}"` : '';
};

const isThematicBreak = (line: string) => /^(?: {0,3}(?:\*\s*){3,}| {0,3}(?:-\s*){3,}| {0,3}(?:_\s*){3,})$/.test(line);

const isBlockStart = (lines: string[], index: number) => {
  const line = lines[index];
  if (!line?.trim()) return true;
  if (parseFence(line) || /^ {0,3}#{1,6}(?:[ \t]+|$)/.test(line) || isThematicBreak(line)) return true;
  if (/^ {0,3}>/.test(line) || (parseListMarker(line)?.indent ?? 4) <= 3) return true;
  return Boolean(lines[index + 1] && line.includes('|') && isTableSeparator(lines[index + 1]));
};

const stripFirstParagraph = (html: string) => {
  const match = /^<p>([\s\S]*?)<\/p>([\s\S]*)$/.exec(html);
  return match ? `${match[1]}${match[2]}` : html;
};

const renderList = (lines: string[], startIndex: number, root: ListMarker) => {
  const items: string[] = [];
  let index = startIndex;
  let hasTask = false;

  while (index < lines.length) {
    const marker = parseListMarker(lines[index]);
    if (!marker || marker.indent !== root.indent || marker.type !== root.type) break;
    const continuation: string[] = [];
    index += 1;
    while (index < lines.length) {
      const candidate = parseListMarker(lines[index]);
      if (candidate && candidate.indent <= root.indent) break;
      if (!lines[index].trim()) {
        continuation.push('');
        index += 1;
        continue;
      }
      if (leadingIndent(lines[index]) <= root.indent) break;
      continuation.push(lines[index]);
      index += 1;
    }

    const task = parseTask(marker.content);
    hasTask ||= task.task;
    const body = [task.content, ...continuation].map((line) => (
      line.trim() ? stripIndent(line, Math.min(root.indent + 2, leadingIndent(line))) : ''
    ));
    const checkbox = task.task
      ? `<input class="agent-task-list__checkbox" type="checkbox" disabled${task.checked ? ' checked' : ''} aria-label="${task.checked ? '已完成' : '未完成'}">`
      : '';
    items.push(`<li${task.task ? ' class="agent-task-list__item"' : ''}>${checkbox}${stripFirstParagraph(renderBlocks(body))}</li>`);
  }

  const start = root.type === 'ol' && root.number !== 1 ? ` start="${Math.max(1, Math.floor(root.number ?? 1))}"` : '';
  const cssClass = hasTask ? ' class="agent-task-list"' : '';
  return { html: `<${root.type}${start}${cssClass}>${items.join('')}</${root.type}>`, nextIndex: index };
};

const renderBlocks = (lines: string[]): string => {
  const blocks: string[] = [];
  let index = 0;

  while (index < lines.length) {
    const line = lines[index];
    if (!line.trim()) {
      index += 1;
      continue;
    }

    const fence = parseFence(line);
    if (fence) {
      const codeLines: string[] = [];
      let cursor = index + 1;
      while (cursor < lines.length && !closesFence(lines[cursor], fence.marker)) codeLines.push(lines[cursor++]);
      blocks.push(`<pre><code${languageClass(fence.info)}>${escapeHtml(codeLines.join('\n'))}</code></pre>`);
      index = cursor < lines.length ? cursor + 1 : cursor;
      continue;
    }

    const heading = /^ {0,3}(#{1,6})(?:[ \t]+(.*?)\s*|)$/.exec(line);
    if (heading) {
      const level = heading[1].length;
      const text = (heading[2] ?? '').replace(/[ \t]+#+[ \t]*$/, '').trim();
      blocks.push(`<h${level}>${renderInline(text)}</h${level}>`);
      index += 1;
      continue;
    }

    if (isThematicBreak(line)) {
      blocks.push('<hr>');
      index += 1;
      continue;
    }

    if (/^ {0,3}>/.test(line)) {
      const quote: string[] = [];
      while (index < lines.length) {
        const match = /^ {0,3}>[ \t]?(.*)$/.exec(lines[index]);
        if (!match) break;
        quote.push(match[1]);
        index += 1;
      }
      blocks.push(`<blockquote>${renderBlocks(quote)}</blockquote>`);
      continue;
    }

    const marker = parseListMarker(line);
    if (marker && marker.indent <= 3) {
      const list = renderList(lines, index, marker);
      blocks.push(list.html);
      index = list.nextIndex;
      continue;
    }

    const nextLine = lines[index + 1];
    if (line.includes('|') && nextLine && isTableSeparator(nextLine)) {
      const headers = tableCells(line);
      const separators = tableCells(nextLine);
      const alignments = headers.map((_, cellIndex) => {
        const cell = separators[cellIndex] ?? '';
        if (cell.startsWith(':') && cell.endsWith(':')) return 'center';
        if (cell.startsWith(':')) return 'left';
        if (cell.endsWith(':')) return 'right';
        return '';
      });
      const cellHtml = (cell: string, tag: 'th' | 'td', cellIndex: number) => {
        const align = alignments[cellIndex];
        return `<${tag}${align ? ` style="text-align:${align}"` : ''}>${renderInline(cell)}</${tag}>`;
      };
      const head = headers.map((cell, cellIndex) => cellHtml(cell, 'th', cellIndex)).join('');
      const rows: string[] = [];
      index += 2;
      while (index < lines.length && lines[index].trim() && lines[index].includes('|')) {
        const cells = tableCells(lines[index]);
        rows.push(`<tr>${headers.map((_, cellIndex) => cellHtml(cells[cellIndex] ?? '', 'td', cellIndex)).join('')}</tr>`);
        index += 1;
      }
      blocks.push(`<div class="agent-markdown-table-wrap"><table><thead><tr>${head}</tr></thead><tbody>${rows.join('')}</tbody></table></div>`);
      continue;
    }

    if (nextLine && /^ {0,3}=+\s*$/.test(nextLine)) {
      blocks.push(`<h1>${renderInline(line.trim())}</h1>`);
      index += 2;
      continue;
    }
    if (nextLine && /^ {0,3}-+\s*$/.test(nextLine) && !isThematicBreak(line)) {
      blocks.push(`<h2>${renderInline(line.trim())}</h2>`);
      index += 2;
      continue;
    }

    const paragraph = [line];
    index += 1;
    while (index < lines.length && lines[index].trim() && !isBlockStart(lines, index)) {
      if (lines[index + 1] && (/^ {0,3}=+\s*$/.test(lines[index + 1]) || /^ {0,3}-+\s*$/.test(lines[index + 1]))) break;
      paragraph.push(lines[index++]);
    }
    blocks.push(`<p>${paragraph.map(renderInline).join('<br>')}</p>`);
  }

  return blocks.join('');
};

/**
 * Renders model-authored Markdown for v-html without accepting raw HTML or unsafe URLs.
 * Incomplete fences and delimiters remain valid intermediate output during token streaming.
 */
export const renderAgentMarkdown = (source: string) => (
  source ? renderBlocks(String(source).replace(/\r\n?/g, '\n').split('\n')) : ''
);
