<template>
  <component :is="iconComponent" v-if="iconComponent" :size="size" aria-hidden="true" />
</template>

<script setup lang="ts">
import { computed, type Component } from 'vue'
import {
  BookOpen,
  Briefcase,
  Camera,
  CodeXml,
  Compass,
  FileText,
  FlaskConical,
  Folder,
  Globe,
  GraduationCap,
  House,
  Image,
  Layers,
  Link2,
  Mail,
  MessageSquare,
  Music,
  NotebookPen,
  Palette,
  Play,
  Rss,
  Search,
  Sparkles,
  Star,
  Tag,
  UserRound,
  Zap,
} from 'lucide-vue-next'

const props = withDefaults(defineProps<{ name?: string; size?: number }>(), { size: 13 })

// 与 noframe-admin/src/constants/navIcons.ts 的图标键保持一致
const ICONS: Record<string, Component> = {
  'book-open': BookOpen,
  briefcase: Briefcase,
  flask: FlaskConical,
  notebook: NotebookPen,
  sparkles: Sparkles,
  user: UserRound,
  home: House,
  search: Search,
  message: MessageSquare,
  code: CodeXml,
  palette: Palette,
  'file-text': FileText,
  image: Image,
  link: Link2,
  star: Star,
  rss: Rss,
  mail: Mail,
  tag: Tag,
  folder: Folder,
  compass: Compass,
  zap: Zap,
  globe: Globe,
  graduation: GraduationCap,
  layers: Layers,
  camera: Camera,
  music: Music,
  play: Play,
}

const iconComponent = computed(() => (props.name ? ICONS[props.name] : undefined))
</script>
