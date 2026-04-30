import { ref, onMounted, onUnmounted } from 'vue'
import * as THREE from 'three'
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js'

export function useThreeScene(containerRef: any) {
  const scene = ref<THREE.Scene | null>(null)
  const camera = ref<THREE.PerspectiveCamera | null>(null)
  const renderer = ref<THREE.WebGLRenderer | null>(null)
  const controls = ref<OrbitControls | null>(null)
  const cargoMeshes = ref<THREE.Mesh[]>([])

  function initScene(equipment: { dimensions: { length: number; width: number; height: number } }) {
    if (!containerRef.value) return

    const { length, width, height } = equipment.dimensions
    const s = new THREE.Scene()
    s.background = new THREE.Color(0xf0f0f0)

    let w = containerRef.value.clientWidth
    let h = containerRef.value.clientHeight
    if (w === 0 || h === 0) {
      // Fallback if layout not ready
      w = 800
      h = 600
    }

    const aspect = w / h
    const cam = new THREE.PerspectiveCamera(45, aspect, 0.1, 10000)
    cam.position.set(length * 2, height * 2, width * 3)

    const rend = new THREE.WebGLRenderer({ antialias: true, alpha: true })
    rend.setSize(w, h)
    rend.shadowMap.enabled = true
    containerRef.value.appendChild(rend.domElement)

    const ambient = new THREE.AmbientLight(0xffffff, 0.6)
    const dirLight = new THREE.DirectionalLight(0xffffff, 0.8)
    dirLight.position.set(length, height * 2, width)
    dirLight.castShadow = true
    s.add(ambient, dirLight)

    // Container wireframe
    const boxGeo = new THREE.BoxGeometry(length, height, width)
    const edges = new THREE.EdgesGeometry(boxGeo)
    const lineMat = new THREE.LineBasicMaterial({ color: 0x2196F3, transparent: true, opacity: 0.6 })
    const wireframe = new THREE.LineSegments(edges, lineMat)
    wireframe.position.set(length / 2, height / 2, width / 2)
    s.add(wireframe)

    const ctrl = new OrbitControls(cam, rend.domElement)
    ctrl.target.set(length / 2, height / 2, width / 2)
    ctrl.update()
    ctrl.enableDamping = true
    ctrl.dampingFactor = 0.05

    scene.value = s
    camera.value = cam
    renderer.value = rend
    controls.value = ctrl

    animate()
  }

  function addCargoMesh(placement: {
    position: { x: number; y: number; z: number }
    placedDimensions: { length: number; width: number; height: number }
  }, color: string) {
    if (!scene.value) return
    const { x, y, z } = placement.position
    const { length, width, height } = placement.placedDimensions
    const geo = new THREE.BoxGeometry(length, height, width)
    const mat = new THREE.MeshPhongMaterial({ color, transparent: true, opacity: 0.9 })
    const mesh = new THREE.Mesh(geo, mat)
    // Backend coords: (x=length, y=width, z=height) -> Three.js (x=length, y=height, z=width)
    mesh.position.set(x + length / 2, z + height / 2, y + width / 2)
    mesh.castShadow = true
    mesh.receiveShadow = true
    scene.value.add(mesh)
    cargoMeshes.value.push(mesh)
    return mesh
  }

  function clearCargoMeshes() {
    if (!scene.value) return
    for (const mesh of cargoMeshes.value) {
      scene.value.remove(mesh)
      mesh.geometry.dispose()
      ;(mesh.material as THREE.Material).dispose()
    }
    cargoMeshes.value = []
  }

  function animate() {
    if (!renderer.value || !scene.value || !camera.value) return
    requestAnimationFrame(animate)
    controls.value?.update()
    renderer.value.render(scene.value, camera.value)
  }

  function resize() {
    if (!containerRef.value || !camera.value || !renderer.value) return
    const w = containerRef.value.clientWidth
    const h = containerRef.value.clientHeight
    camera.value.aspect = w / h
    camera.value.updateProjectionMatrix()
    renderer.value.setSize(w, h)
  }

  onMounted(() => {
    window.addEventListener('resize', resize)
  })

  onUnmounted(() => {
    window.removeEventListener('resize', resize)
    renderer.value?.dispose()
    controls.value?.dispose()
  })

  return {
    scene,
    camera,
    renderer,
    controls,
    initScene,
    addCargoMesh,
    clearCargoMeshes,
    resize,
  }
}
