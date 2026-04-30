import * as THREE from 'three'

export interface PdfPlacement {
  cargoId: string
  position: { x: number; y: number; z: number }
  placedDimensions: { length: number; width: number; height: number }
  color: string
}

export interface PdfEquipment {
  dimensions: { length: number; width: number; height: number }
  name?: string
}

function createTextSprite(text: string, opts?: { fontsize?: number; color?: string; canvasWidth?: number }): THREE.Sprite {
  const fontSize = opts?.fontsize || 64
  const color = opts?.color || '#333333'
  const cw = opts?.canvasWidth || 512
  const ch = Math.round(cw / 4)
  const canvas = document.createElement('canvas')
  const ctx = canvas.getContext('2d')!
  canvas.width = cw
  canvas.height = ch
  ctx.fillStyle = color
  ctx.font = `bold ${fontSize}px Arial, sans-serif`
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.fillText(text, cw / 2, ch / 2)
  const texture = new THREE.CanvasTexture(canvas)
  const material = new THREE.SpriteMaterial({ map: texture, depthTest: false })
  const sprite = new THREE.Sprite(material)
  sprite.scale.set(cw / 3.2, ch / 3.2, 1)
  return sprite
}

export class PdfThreeRenderer {
  private canvas: HTMLCanvasElement
  private renderer: THREE.WebGLRenderer
  private scene: THREE.Scene
  private camera: THREE.PerspectiveCamera
  private sceneObjects: THREE.Object3D[] = []

  constructor(width = 1200, height = 800) {
    this.canvas = document.createElement('canvas')
    this.canvas.width = width
    this.canvas.height = height

    this.renderer = new THREE.WebGLRenderer({ canvas: this.canvas, antialias: true, alpha: false })
    this.renderer.setSize(width, height)
    this.renderer.setPixelRatio(1.5)
    this.renderer.shadowMap.enabled = true

    this.scene = new THREE.Scene()
    this.scene.background = new THREE.Color(0xe0e0e0)

    this.camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 20000)
  }

  render(
    equipment: PdfEquipment,
    placements: PdfPlacement[],
    opts?: {
      filterCargoId?: string
      showDimensions?: boolean
    }
  ): string {
    this.clearSceneObjects()
    this.scene.clear()
    this.scene.background = new THREE.Color(0xe0e0e0)

    const { length, width, height } = equipment.dimensions

    // Elevated isometric view from above-left-front showing three faces
    // (front long face, left end, and top) — mirrored and pulled back
    this.camera.position.set(length * -0.3, height * 2.2, width * 3.5)
    this.camera.lookAt(length * 0.5, height * 0.5, width * 0.5)
    this.camera.updateProjectionMatrix()

    // Lights
    const ambient = new THREE.AmbientLight(0xffffff, 0.7)
    const dirLight = new THREE.DirectionalLight(0xffffff, 0.9)
    dirLight.position.set(length * 1.5, height * 3, width * 2)
    dirLight.castShadow = true
    this.scene.add(ambient, dirLight)

    // Container wireframe - RED like the sample PDF
    // Shift to (length/2, height/2, width/2) so it aligns with cargo positions
    const boxGeo = new THREE.BoxGeometry(length, height, width)
    const edges = new THREE.EdgesGeometry(boxGeo)
    const lineMat = new THREE.LineBasicMaterial({ color: 0xcc0000, transparent: true, opacity: 0.85, linewidth: 2 })
    const wireframe = new THREE.LineSegments(edges, lineMat)
    wireframe.position.set(length / 2, height / 2, width / 2)
    this.scene.add(wireframe)

    // Filter placements
    const filtered = opts?.filterCargoId
      ? placements.filter((p) => p.cargoId === opts.filterCargoId)
      : placements

    // Cargo meshes
    for (const p of filtered) {
      const { x, y, z } = p.position
      const { length: pl, width: pw, height: ph } = p.placedDimensions
      const geo = new THREE.BoxGeometry(pl, ph, pw)
      const mat = new THREE.MeshPhongMaterial({
        color: p.color || '#4A90D9',
        transparent: true,
        opacity: 0.92,
        shininess: 30,
      })
      const mesh = new THREE.Mesh(geo, mat)
      // Backend coords: (x=length, y=width, z=height) -> Three.js (x=length, y=height, z=width)
      mesh.position.set(x + pl / 2, z + ph / 2, y + pw / 2)
      mesh.castShadow = true
      mesh.receiveShadow = true
      this.scene.add(mesh)
      this.sceneObjects.push(mesh)

      // Add white edge lines for each cargo (like sample PDF)
      const cargoEdges = new THREE.EdgesGeometry(geo)
      const cargoLineMat = new THREE.LineBasicMaterial({ color: 0xffffff, transparent: true, opacity: 0.5 })
      const cargoWire = new THREE.LineSegments(cargoEdges, cargoLineMat)
      cargoWire.position.copy(mesh.position)
      this.scene.add(cargoWire)
      this.sceneObjects.push(cargoWire as any)

      // Add dimension label on cargo top face
      const dimText = `${pl.toFixed(0)}×${pw.toFixed(0)}×${ph.toFixed(0)}`
      const dimLabel = createTextSprite(dimText, { fontsize: 36, color: '#333333' })
      dimLabel.position.set(x + pl / 2, z + ph + 2, y + pw / 2)
      const labelW = Math.max(pl * 0.6, 40)
      dimLabel.scale.set(labelW, labelW * 0.16, 1)
      this.scene.add(dimLabel)
      this.sceneObjects.push(dimLabel)
    }

    // Container title label (top of the image, positioned right of center)
    if (equipment.name) {
      const titleLabel = createTextSprite(equipment.name, { fontsize: 72, color: '#222222', canvasWidth: 1024 })
      titleLabel.position.set(length * 0.4, height * 1.45, width * 0.3)
      titleLabel.scale.set(320, 60, 1)
      this.scene.add(titleLabel)
      this.sceneObjects.push(titleLabel)
    }

    // Render 3D scene
    this.renderer.render(this.scene, this.camera)

    // Copy WebGL canvas to a new 2D canvas for annotations
    const w = this.canvas.width
    const h = this.canvas.height
    const canvas2d = document.createElement('canvas')
    canvas2d.width = w
    canvas2d.height = h
    const ctx2d = canvas2d.getContext('2d')!
    ctx2d.drawImage(this.canvas, 0, 0)

    // 2D dimension annotations with arrows
    if (opts?.showDimensions !== false) {
      this.draw2DDimensionAnnotations(ctx2d, equipment.dimensions, w, h)
    }

    return canvas2d.toDataURL('image/png', 0.95)
  }

  private draw2DDimensionAnnotations(
    ctx: CanvasRenderingContext2D,
    dims: { length: number; width: number; height: number },
    cw: number,
    ch: number
  ) {
    const { length, width, height } = dims

    const project = (x: number, y: number, z: number) => {
      const v = new THREE.Vector3(x, y, z)
      v.project(this.camera)
      return {
        x: (v.x + 1) * 0.5 * cw,
        y: (-v.y + 1) * 0.5 * ch,
      }
    }

    // Length - bottom front edge (0,0,0) -> (length,0,0)
    const lenP1 = project(0, 0, 0)
    const lenP2 = project(length, 0, 0)
    this.drawDimLine(ctx, lenP1, lenP2, length.toFixed(1), 40)

    // Width - top left edge (0,height,0) -> (0,height,width)
    const widP1 = project(0, height, 0)
    const widP2 = project(0, height, width)
    this.drawDimLine(ctx, widP1, widP2, width.toFixed(1), 40)

    // Height - back left edge (0,0,width) -> (0,height,width)
    const hgtP1 = project(0, 0, width)
    const hgtP2 = project(0, height, width)
    this.drawDimLine(ctx, hgtP1, hgtP2, height.toFixed(1), 40)
  }

  private drawDimLine(
    ctx: CanvasRenderingContext2D,
    p1: { x: number; y: number },
    p2: { x: number; y: number },
    text: string,
    offset: number
  ) {
    const dx = p2.x - p1.x
    const dy = p2.y - p1.y
    const len = Math.sqrt(dx * dx + dy * dy)
    if (len < 1) return

    const nx = dx / len
    const ny = dy / len
    const px = ny
    const py = -nx

    const o1 = { x: p1.x + px * offset, y: p1.y + py * offset }
    const o2 = { x: p2.x + px * offset, y: p2.y + py * offset }

    ctx.save()
    ctx.strokeStyle = '#333333'
    ctx.fillStyle = '#333333'
    ctx.lineWidth = 1.5

    // Extension lines
    ctx.beginPath()
    ctx.moveTo(p1.x, p1.y)
    ctx.lineTo(o1.x, o1.y)
    ctx.moveTo(p2.x, p2.y)
    ctx.lineTo(o2.x, o2.y)
    ctx.stroke()

    // Dimension line
    ctx.beginPath()
    ctx.moveTo(o1.x, o1.y)
    ctx.lineTo(o2.x, o2.y)
    ctx.stroke()

    // Arrows
    const arrowSize = 10
    this.drawArrowHead(ctx, o1.x, o1.y, nx, ny, arrowSize)
    this.drawArrowHead(ctx, o2.x, o2.y, -nx, -ny, arrowSize)

    // Text label
    const midX = (o1.x + o2.x) / 2 + px * 22
    const midY = (o1.y + o2.y) / 2 + py * 22
    ctx.font = 'bold 28px Arial, sans-serif'
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'
    ctx.fillText(text, midX, midY)

    ctx.restore()
  }

  private drawArrowHead(
    ctx: CanvasRenderingContext2D,
    x: number,
    y: number,
    dirX: number,
    dirY: number,
    size: number
  ) {
    const angle = Math.atan2(dirY, dirX)
    ctx.beginPath()
    ctx.moveTo(x, y)
    ctx.lineTo(
      x - size * Math.cos(angle - Math.PI / 6),
      y - size * Math.sin(angle - Math.PI / 6)
    )
    ctx.moveTo(x, y)
    ctx.lineTo(
      x - size * Math.cos(angle + Math.PI / 6),
      y - size * Math.sin(angle + Math.PI / 6)
    )
    ctx.stroke()
  }

  private clearSceneObjects() {
    for (const obj of this.sceneObjects) {
      this.scene.remove(obj)
      if ((obj as any).geometry) (obj as any).geometry.dispose()
      if ((obj as any).material) {
        const mat = (obj as any).material
        if (Array.isArray(mat)) mat.forEach((m: any) => m.dispose())
        else mat.dispose()
      }
    }
    this.sceneObjects = []
  }

  dispose() {
    this.clearSceneObjects()
    this.renderer.dispose()
  }
}
