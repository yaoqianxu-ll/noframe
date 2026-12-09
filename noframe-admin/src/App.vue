<template>
  <n-config-provider :theme="darkTheme" :locale="zhCN" :date-locale="dateZhCN" :theme-overrides="themeOverrides">
    <n-message-provider>
      <n-dialog-provider>
        <RouterView />
      </n-dialog-provider>
    </n-message-provider>
  </n-config-provider>
</template>

<script setup lang="ts">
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

const themeOverrides: GlobalThemeOverrides = {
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
</script>
