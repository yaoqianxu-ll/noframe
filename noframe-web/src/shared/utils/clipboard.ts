/*!
 * @author 程序员七七
 * 抖音号：程序员七七
 * 网站：https://chat4j.com
 * 微信：CODER-77
 */

export const getPastedImageFiles = (event: ClipboardEvent) => {
  const clipboardData = event.clipboardData;
  const itemFiles = Array.from(clipboardData?.items ?? [])
    .filter((item) => item.kind === 'file' && item.type.startsWith('image/'))
    .map((item) => item.getAsFile())
    .filter((file): file is File => Boolean(file));

  if (itemFiles.length) return itemFiles;
  return Array.from(clipboardData?.files ?? []).filter((file) => file.type.startsWith('image/'));
};

export const getPastedText = (event: ClipboardEvent) => event.clipboardData?.getData('text/plain') ?? '';

export const insertTextAtTextareaCursor = (textarea: HTMLTextAreaElement, text: string) => {
  const start = textarea.selectionStart ?? textarea.value.length;
  const end = textarea.selectionEnd ?? textarea.value.length;
  const nextValue = `${textarea.value.slice(0, start)}${text}${textarea.value.slice(end)}`;
  textarea.value = nextValue;

  const nextCursor = start + text.length;
  textarea.setSelectionRange(nextCursor, nextCursor);
  textarea.dispatchEvent(new Event('input', { bubbles: true }));
};
