import { ENTITY_ORDER, type Change, type ForcedPlan } from './protocol'

/** Changes sent to the computer per request. Small enough to finish well inside the request timeout. */
export const PUSH_BATCH_SIZE = 500

/**
 * Orders local changes so that any prefix of the list can be applied on its own: the computer
 * applies upserts parent-first only within ONE request, so a child must never travel before its
 * parent. Upserts come first (entities in {@link ENTITY_ORDER}, items parent-first), then deletes
 * in reverse entity order, which matches how the computer orders a single request.
 */
export function orderForPush(changes: Change[]): Change[] {
  const upserts = changes.filter((c) => !c.deleted)
  const deletes = changes.filter((c) => c.deleted)
  const out: Change[] = []
  for (const entity of ENTITY_ORDER) {
    const group = upserts.filter((c) => c.entity === entity)
    out.push(...(entity === 'item' ? itemsParentFirst(group) : group))
  }
  for (const entity of [...ENTITY_ORDER].reverse()) out.push(...deletes.filter((c) => c.entity === entity))
  // anything of an unknown entity still goes (the computer reports it as skipped)
  out.push(...changes.filter((c) => !ENTITY_ORDER.includes(c.entity)))
  return out
}

function itemsParentFirst(items: Change[]): Change[] {
  const byKey = new Map(items.map((c) => [c.key, c]))
  const done = new Set<string>()
  const out: Change[] = []
  const visit = (c: Change, trail: Set<string>) => {
    if (done.has(c.key) || trail.has(c.key)) return // already placed, or a cycle (the computer reports it)
    trail.add(c.key)
    const parentKey = c.data?.parentKey
    const parent = typeof parentKey === 'string' ? byKey.get(parentKey) : undefined
    if (parent) visit(parent, trail)
    done.add(c.key)
    out.push(c)
  }
  for (const c of items) visit(c, new Set())
  return out
}

export function chunk<T>(list: T[], size: number): T[][] {
  if (!(size >= 1)) throw new RangeError('chunk size must be at least 1')
  const out: T[][] = []
  for (let i = 0; i < list.length; i += size) out.push(list.slice(i, i + size))
  return out
}

/**
 * Cuts a whole-plan copy into pieces of at most `size` rows, parents first. The computer deletes
 * the rows a copy lacks, so a split copy tells it what to keep: every piece but the last is
 * marked `more`, and the last carries the `entity:key` of all rows. A copy that fits stays whole.
 */
export function splitForcedPlan(f: ForcedPlan, size = PUSH_BATCH_SIZE): ForcedPlan[] {
  const rows = orderForPush(f.changes)
  if (rows.length <= size) return [f]
  const pieces = chunk(rows, size)
  return pieces.map((changes, i) => {
    const last = i === pieces.length - 1
    return {
      planKey: f.planKey, planName: f.planName, requestedAt: f.requestedAt, changes,
      ...(last ? { keep: rows.map((c) => `${c.entity}:${c.key}`) } : { more: true }),
    }
  })
}
