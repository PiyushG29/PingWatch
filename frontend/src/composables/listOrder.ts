export function moveItem(items: number[], id: number, step: number): number[] {
  const from = items.indexOf(id)
  const to = from + step
  if (from < 0 || to < 0 || to >= items.length) return [...items]
  const result = [...items]
  ;[result[from], result[to]] = [result[to], result[from]]
  return result
}
