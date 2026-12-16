export type SpatialItemType = 'article' | 'work' | 'lab'

export interface SpatialItem {
  id: string
  type: SpatialItemType
  title: string
  meta: string
  path: string
}

export const SPATIAL_TYPE_LABELS: Record<SpatialItemType, string> = {
  article: 'JOURNAL',
  work: 'WORK',
  lab: 'LAB',
}
