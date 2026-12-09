<template>
  <n-config-provider
    :theme="naiveTheme"
    :locale="zhCN"
    :date-locale="dateZhCN"
    :theme-overrides="themeOverrides"
  >
    <n-message-provider>
      <n-dialog-provider>
        <RouterView />
      </n-dialog-provider>
    </n-message-provider>
  </n-config-provider>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { RouterView } from 'vue-router'
import {
  NConfigProvider,
  NDialogProvider,
  NMessageProvider,
  darkTheme,
  dateZhCN,
  zhCN,
  type GlobalThemeOverrides,
} from 'naive-ui'
import { useAdminThemeStore } from '@/stores/theme'

const themeStore = useAdminThemeStore()

const naiveTheme = computed(() => (themeStore.isDark ? darkTheme : null))

const darkOverrides: GlobalThemeOverrides = {
  common: {
    primaryColor: '#c8ff2e',
    primaryColorHover: '#d6ff5c',
    primaryColorPressed: '#b3e623',
    primaryColorSuppl: '#c8ff2e',
    infoColor: '#5c9dff',
    successColor: '#4ade80',
    warningColor: '#fbbf24',
    errorColor: '#f87171',
    bodyColor: '#0b0b0c',
    cardColor: '#141416',
    modalColor: '#17171a',
    popoverColor: '#1b1b1f',
    tableColor: '#141416',
    inputColor: '#17171a',
    borderColor: '#2a2a2f',
    textColorBase: '#f2efe9',
    textColor1: '#f2efe9',
    textColor2: '#c9c6c0',
    textColor3: '#8d8d93',
    borderRadius: '10px',
    fontFamily: 'Inter, "PingFang SC", "Microsoft YaHei", system-ui, sans-serif',
  },
  Layout: {
    siderColor: '#0e0e10',
    headerColor: '#0e0e10',
    contentColor: '#0b0b0c',
  },
  Menu: {
    itemColorActive: 'rgba(200, 255, 46, 0.12)',
    itemColorActiveHover: 'rgba(200, 255, 46, 0.18)',
    itemTextColorActive: '#c8ff2e',
    itemIconColorActive: '#c8ff2e',
    itemTextColorActiveHover: '#c8ff2e',
    itemIconColorActiveHover: '#c8ff2e',
  },
  DataTable: {
    thColor: '#17171a',
    tdColor: '#141416',
    tdColorHover: '#19191d',
    borderColor: '#242428',
  },
}

const lightOverrides: GlobalThemeOverrides = {
  common: {
    primaryColor: '#5f7a00',
    primaryColorHover: '#6f8f00',
    primaryColorPressed: '#4f6500',
    primaryColorSuppl: '#5f7a00',
    infoColor: '#2f6fd0',
    successColor: '#2f7d4f',
    warningColor: '#b45309',
    errorColor: '#c0392b',
    bodyColor: '#f6f3ec',
    cardColor: '#fffdf8',
    modalColor: '#fffdf8',
    popoverColor: '#fffdf8',
    tableColor: '#fffdf8',
    inputColor: '#f5f1e9',
    borderColor: '#ded8cb',
    textColorBase: '#171614',
    textColor1: '#171614',
    textColor2: '#4a4741',
    textColor3: '#767268',
    borderRadius: '10px',
    fontFamily: 'Inter, "PingFang SC", "Microsoft YaHei", system-ui, sans-serif',
  },
  Layout: {
    siderColor: '#efeae0',
    headerColor: '#fffdf8',
    contentColor: '#f6f3ec',
  },
  Menu: {
    color: '#efeae0',
    itemColorActive: 'rgba(95, 122, 0, 0.1)',
    itemColorActiveHover: 'rgba(95, 122, 0, 0.16)',
    itemTextColorActive: '#5f7a00',
    itemIconColorActive: '#5f7a00',
    itemTextColorActiveHover: '#5f7a00',
    itemIconColorActiveHover: '#5f7a00',
  },
  DataTable: {
    thColor: '#f3efe6',
    tdColor: '#fffdf8',
    tdColorHover: '#f7f4ed',
    borderColor: '#e8e2d6',
  },
  Card: {
    color: '#fffdf8',
    borderColor: '#e8e2d6',
  },
}

const themeOverrides = computed(() => (themeStore.isDark ? darkOverrides : lightOverrides))
</script>
