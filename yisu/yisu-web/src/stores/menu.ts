import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchMenuTree } from '@/api/config'

export interface MenuNode {
  id: string | number
  label: string
  path?: string
  url?: string
  children?: MenuNode[]
  icon?: string
  order?: number
}

function normalizeMenu(nodes: unknown[]): MenuNode[] {
  return nodes.map((n: any) => {
    const normalized: MenuNode = {
      id: n.id,
      label: n.label,
      icon: n.icon,
      order: n.sortOrder ?? n.order,
      children: n.children ? normalizeMenu(n.children) : undefined,
    }
    const link: string = n.link || n.path || n.url || ''
    if (link.startsWith('http')) {
      normalized.url = link
    } else if (link) {
      normalized.path = link
    }
    return normalized
  })
}

export const useMenuStore = defineStore('menu', () => {
  const tree = ref<MenuNode[]>([])
  const loaded = ref(false)

  async function loadMenu(): Promise<void> {
    try {
      const data = await fetchMenuTree()
      tree.value = Array.isArray(data) ? normalizeMenu(data) : []
      loaded.value = true
    } catch {
      tree.value = []
      loaded.value = true
    }
  }

  return {
    tree,
    loaded,
    loadMenu,
  }
})
