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

export const useMenuStore = defineStore('menu', () => {
  const tree = ref<MenuNode[]>([])
  const loaded = ref(false)

  async function loadMenu(): Promise<void> {
    try {
      const data = await fetchMenuTree()
      tree.value = Array.isArray(data) ? data : []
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
