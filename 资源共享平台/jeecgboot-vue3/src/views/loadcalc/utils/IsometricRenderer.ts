export interface Equipment {
  length: number
  width: number
  height: number
  name?: string
}

export interface PlacedCargo {
  cargoId: string
  cargoName: string
  posX: number
  posY: number
  posZ: number
  length: number
  width: number
  height: number
  color: string
}

export interface IsometricRenderOptions {
  width: number
  height: number
  equipment: Equipment
  cargos: PlacedCargo[]
  showDimensions?: boolean
}

// Dimetric projection angles
const COS30 = Math.cos(Math.PI / 6) // ≈ 0.866
const SIN30 = 0.5
const Z_BOOST = 1.0 // No height amplification

/**
 * Dimetric projection — long face extends left-down, door end visible on left.
 * X axis (container length): left-down on screen
 * Y axis (container width): left-up on screen
 * Z axis: straight up × boost
 *
 * Visible faces: front long face (XZ), door-end face (YZ on left), top (XY)
 */
function project(x: number, y: number, z: number): { sx: number; sy: number } {
  return {
    sx: -(x + y) * COS30,
    sy: (x - y) * SIN30 - z * Z_BOOST,
  }
}

export function renderIsometric(options: IsometricRenderOptions): HTMLCanvasElement {
  const { width, height, equipment, cargos, showDimensions = true } = options
  const canvas = document.createElement('canvas')
  canvas.width = width
  canvas.height = height
  const ctx = canvas.getContext('2d')!

  // White background
  ctx.fillStyle = '#ffffff'
  ctx.fillRect(0, 0, width, height)

  const { length: L, width: W, height: H } = equipment

  // Project all 8 container corners to find bounds
  const corners3d = [
    [0, 0, 0], [L, 0, 0], [L, W, 0], [0, W, 0],
    [0, 0, H], [L, 0, H], [L, W, H], [0, W, H],
  ]
  const projected = corners3d.map(([x, y, z]) => project(x, y, z))
  const minSx = Math.min(...projected.map(p => p.sx))
  const maxSx = Math.max(...projected.map(p => p.sx))
  const minSy = Math.min(...projected.map(p => p.sy))
  const maxSy = Math.max(...projected.map(p => p.sy))

  const totalW = maxSx - minSx
  const totalH = maxSy - minSy
  const margin = 70
  const scale = Math.min((width - margin * 2) / totalW, (height - margin * 2) / totalH)

  // Center the drawing with extra headroom for title
  const centerX = width / 2 - (minSx + maxSx) / 2 * scale
  const centerY = height / 2 - (minSy + maxSy) / 2 * scale + margin * 0.3

  function toScreen(x3: number, y3: number, z3: number): [number, number] {
    const { sx, sy } = project(x3, y3, z3)
    return [sx * scale + centerX, sy * scale + centerY]
  }

  // Painter's algorithm: items closer to camera drawn later (larger key = drawn last)
  // In this projection, larger x+y+z means closer to the viewer
  function sortKey(c: PlacedCargo): number {
    return c.posX + c.posY + c.posZ
  }

  // ---- Draw cargo boxes (sorted back to front) ----
  const sorted = [...cargos].sort((a, b) => sortKey(a) - sortKey(b))

  for (const cargo of sorted) {
    drawCargoBox(ctx, cargo, toScreen)
  }

  // ---- Draw equipment wireframe ----
  drawEquipmentWireframe(ctx, equipment, toScreen)

  // ---- Container title ----
  if (equipment.name) {
    const titlePt = toScreen(L * 0.5, W * 0.6, H + 80)
    ctx.fillStyle = '#111111'
    ctx.font = 'bold 16px Arial, sans-serif'
    ctx.textAlign = 'center'
    ctx.textBaseline = 'bottom'
    ctx.fillText(equipment.name, titlePt[0], titlePt[1])
  }

  // ---- Dimension annotations ----
  if (showDimensions) {
    drawDimensionAnnotations(ctx, equipment, toScreen)
  }

  return canvas
}

// ========== Cargo box ==========

function drawCargoBox(
  ctx: CanvasRenderingContext2D,
  c: PlacedCargo,
  toScreen: (x: number, y: number, z: number) => [number, number]
) {
  const { posX: x, posY: y, posZ: z, length: dx, width: dy, height: dz, color } = c

  // 8 corners in world coords
  const c000 = toScreen(x, y, z)               // front-bottom-left
  const c100 = toScreen(x + dx, y, z)           // front-bottom-right
  const c110 = toScreen(x + dx, y + dy, z)      // front-top-right
  const c010 = toScreen(x, y + dy, z)           // front-top-left
  const c001 = toScreen(x, y, z + dz)           // back-bottom-left
  const c101 = toScreen(x + dx, y, z + dz)      // back-bottom-right
  const c111 = toScreen(x + dx, y + dy, z + dz) // back-top-right
  const c011 = toScreen(x, y + dy, z + dz)      // back-top-left

  const baseColor = color || '#4A90D9'

  // 1. LEFT face (y=0 side): c000-c100-c101-c001
  drawFace(ctx, [c000, c100, c101, c001], shadeColor(baseColor, 0.85))

  // 2. RIGHT face (x=dx side): c100-c110-c111-c101
  drawFace(ctx, [c100, c110, c111, c101], shadeColor(baseColor, 0.65))

  // 3. TOP face (z=dz side): c001-c101-c111-c011
  drawFace(ctx, [c001, c101, c111, c011], shadeColor(baseColor, 1.15))

  // White edge highlights
  ctx.strokeStyle = 'rgba(255,255,255,0.55)'
  ctx.lineWidth = 1.2
  const allPoints = [c000, c100, c110, c010, c001, c101, c111, c011]
  ctx.beginPath()
  ctx.moveTo(allPoints[0][0], allPoints[0][1])
  for (let i = 1; i < allPoints.length; i++) {
    ctx.lineTo(allPoints[i][0], allPoints[i][1])
  }
  ctx.closePath()
  ctx.stroke()

  // Top face outline
  ctx.beginPath()
  ctx.moveTo(c001[0], c001[1])
  ctx.lineTo(c101[0], c101[1])
  ctx.lineTo(c111[0], c111[1])
  ctx.lineTo(c011[0], c011[1])
  ctx.closePath()
  ctx.stroke()

  // Vertical edges
  ctx.beginPath()
  ctx.moveTo(c000[0], c000[1]); ctx.lineTo(c001[0], c001[1])
  ctx.moveTo(c100[0], c100[1]); ctx.lineTo(c101[0], c101[1])
  ctx.moveTo(c110[0], c110[1]); ctx.lineTo(c111[0], c111[1])
  ctx.moveTo(c010[0], c010[1]); ctx.lineTo(c011[0], c011[1])
  ctx.stroke()
}

function drawFace(ctx: CanvasRenderingContext2D, pts: [number, number][], fill: string) {
  ctx.beginPath()
  ctx.moveTo(pts[0][0], pts[0][1])
  for (let i = 1; i < pts.length; i++) {
    ctx.lineTo(pts[i][0], pts[i][1])
  }
  ctx.closePath()
  ctx.fillStyle = fill
  ctx.fill()
}

// ========== Container wireframe ==========

function drawEquipmentWireframe(
  ctx: CanvasRenderingContext2D,
  eq: Equipment,
  toScreen: (x: number, y: number, z: number) => [number, number]
) {
  const { length: L, width: W, height: H } = eq

  const fbl = toScreen(0, 0, 0)
  const fbr = toScreen(L, 0, 0)
  const ftr = toScreen(L, W, 0)
  const ftl = toScreen(0, W, 0)
  const bbl = toScreen(0, 0, H)
  const bbr = toScreen(L, 0, H)
  const btr = toScreen(L, W, H)
  const btl = toScreen(0, W, H)

  ctx.strokeStyle = '#cc0000'
  ctx.lineWidth = 2.5
  ctx.lineJoin = 'round'

  // Bottom face (floor)
  ctx.beginPath()
  ctx.moveTo(fbl[0], fbl[1])
  ctx.lineTo(fbr[0], fbr[1])
  ctx.lineTo(ftr[0], ftr[1])
  ctx.lineTo(ftl[0], ftl[1])
  ctx.closePath()
  ctx.stroke()

  // Top face
  ctx.beginPath()
  ctx.moveTo(bbl[0], bbl[1])
  ctx.lineTo(bbr[0], bbr[1])
  ctx.lineTo(btr[0], btr[1])
  ctx.lineTo(btl[0], btl[1])
  ctx.closePath()
  ctx.stroke()

  // Vertical risers
  ctx.beginPath()
  ctx.moveTo(fbl[0], fbl[1]); ctx.lineTo(bbl[0], bbl[1])
  ctx.moveTo(fbr[0], fbr[1]); ctx.lineTo(bbr[0], bbr[1])
  ctx.moveTo(ftr[0], ftr[1]); ctx.lineTo(btr[0], btr[1])
  ctx.moveTo(ftl[0], ftl[1]); ctx.lineTo(btl[0], btl[1])
  ctx.stroke()
}

// ========== Dimension annotations ==========

function drawDimensionAnnotations(
  ctx: CanvasRenderingContext2D,
  eq: Equipment,
  toScreen: (x: number, y: number, z: number) => [number, number]
) {
  const { length: L, width: W, height: H } = eq
  const gap = 30 // pixels offset from edges

  // --- Length (along X, at bottom-front edge) ---
  drawDim(ctx, toScreen(0, 0, 0), toScreen(L, 0, 0),
    `${L.toFixed(0)} cm`, gap, 'bottom')

  // --- Width (along Y, at bottom-right edge) ---
  drawDim(ctx, toScreen(L, 0, 0), toScreen(L, W, 0),
    `${W.toFixed(0)} cm`, gap, 'right')

  // --- Height (along Z, at back-left edge) ---
  drawDim(ctx, toScreen(0, W, 0), toScreen(0, W, H),
    `${H.toFixed(0)} cm`, gap, 'left')
}

function drawDim(
  ctx: CanvasRenderingContext2D,
  p1: [number, number],
  p2: [number, number],
  label: string,
  gap: number,
  side: 'bottom' | 'right' | 'left'
) {
  const dx = p2[0] - p1[0]
  const dy = p2[1] - p1[1]
  const len = Math.sqrt(dx * dx + dy * dy)
  if (len < 1) return

  // Normal and perpendicular
  const nx = dx / len
  const ny = dy / len
  const px = -ny
  const py = nx

  // Offset points
  const o1x = p1[0] + px * gap
  const o1y = p1[1] + py * gap
  const o2x = p2[0] + px * gap
  const o2y = p2[1] + py * gap

  ctx.strokeStyle = '#333333'
  ctx.fillStyle = '#333333'
  ctx.lineWidth = 1.2

  // Extension lines from edge to dimension line
  ctx.beginPath()
  ctx.moveTo(p1[0], p1[1]); ctx.lineTo(o1x, o1y)
  ctx.moveTo(p2[0], p2[1]); ctx.lineTo(o2x, o2y)
  ctx.stroke()

  // Dimension line
  ctx.beginPath()
  ctx.moveTo(o1x, o1y); ctx.lineTo(o2x, o2y)
  ctx.stroke()

  // Arrowheads
  drawArrow(ctx, o1x, o1y, nx, ny)
  drawArrow(ctx, o2x, o2y, -nx, -ny)

  // Label
  const midX = (o1x + o2x) / 2 + px * 18
  const midY = (o1y + o2y) / 2 + py * 18
  ctx.font = 'bold 13px Arial, sans-serif'
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'

  // Background for text readability
  const textW = ctx.measureText(label).width + 8
  ctx.fillStyle = '#ffffff'
  ctx.fillRect(midX - textW / 2, midY - 9, textW, 18)
  ctx.fillStyle = '#333333'
  ctx.fillText(label, midX, midY)
}

function drawArrow(
  ctx: CanvasRenderingContext2D,
  x: number, y: number,
  dirX: number, dirY: number
) {
  const size = 8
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

// ========== Color utilities ==========

function shadeColor(hex: string, factor: number): string {
  const clean = hex.replace('#', '')
  const r = Math.min(255, Math.max(0, Math.round(parseInt(clean.substring(0, 2), 16) * factor)))
  const g = Math.min(255, Math.max(0, Math.round(parseInt(clean.substring(2, 4), 16) * factor)))
  const b = Math.min(255, Math.max(0, Math.round(parseInt(clean.substring(4, 6), 16) * factor)))
  return `rgb(${r},${g},${b})`
}
