<template>
  <template v-if="!item.meta?.hidden">
    <!-- 只有一个子路由或没有子路由 -->
    <template v-if="!item.children || item.children.length === 0">
      <el-menu-item :index="resolvePath(item.path)">
        <el-icon v-if="item.meta?.icon">
          <component :is="item.meta.icon" />
        </el-icon>
        <template #title>{{ item.meta?.title }}</template>
      </el-menu-item>
    </template>

    <!-- 有多个子路由 -->
    <el-sub-menu v-else :index="resolvePath(item.path)">
      <template #title>
        <el-icon v-if="item.meta?.icon">
          <component :is="item.meta.icon" />
        </el-icon>
        <span>{{ item.meta?.title }}</span>
      </template>
      <sidebar-item
        v-for="child in item.children"
        :key="child.path"
        :item="child"
        :base-path="resolvePath(child.path)"
      />
    </el-sub-menu>
  </template>
</template>

<script setup>
import { computed } from 'vue'
import { resolve } from 'path-browserify'

const props = defineProps({
  item: { type: Object, required: true },
  basePath: { type: String, default: '' },
})

const resolvePath = (routePath) => {
  if (routePath.startsWith('/')) return routePath
  if (props.basePath.startsWith('/')) {
    return `${props.basePath}/${routePath}`.replace(/\/+/g, '/')
  }
  return `/${props.basePath}/${routePath}`.replace(/\/+/g, '/')
}
</script>
