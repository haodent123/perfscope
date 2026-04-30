import { ref } from 'vue'
import jsPDF from 'jspdf'
import html2canvas from 'html2canvas'
import { renderIsometric, type Equipment, type PlacedCargo } from '@/utils/IsometricRenderer'

export interface PdfCargo {
  id: string
  name: string
  length: number
  width: number
  height: number
  weightPerPiece: number
  quantity: number
  color: string
}

export interface PdfResult {
  containerIndex: number
  equipmentName: string
  equipmentDimensions: { length: number; width: number; height: number }
  totalPieces: number
  totalWeightKg: number
  totalVolumeCbm: number
  floorLengthUsed: number
  placedCargos: PdfPlacedCargo[]
}

export interface PdfPlacedCargo {
  cargoId: string
  cargoName: string
  pieceNo: number
  posX: number
  posY: number
  posZ: number
  length: number
  width: number
  height: number
  weight: number
  color: string
}

export interface PdfExportData {
  referenceNo: string
  createdAt: string
  cargos: PdfCargo[]
  results: PdfResult[]
}

export function usePdfExport() {
  const isExporting = ref(false)
  const progress = ref(0)

  async function exportToPdf(data: PdfExportData) {
    isExporting.value = true
    progress.value = 0

    const container = document.createElement('div')
    container.style.cssText = 'position:fixed;left:-9999px;top:0;z-index:-1;'
    document.body.appendChild(container)

    const doc = new jsPDF({ unit: 'mm', format: 'a4' })

    try {
      const totalPages = data.results.reduce((sum, r) => {
        const uniqueCount = new Set(r.placedCargos.map((p) => p.cargoId)).size
        return sum + 1 + Math.ceil(uniqueCount / 4)
      }, 0)

      let pageNum = 1

      for (let ri = 0; ri < data.results.length; ri++) {
        const result = data.results[ri]

        // ====== Summary Page ======
        if (ri > 0) doc.addPage()

        const summaryDom = buildSummaryDom(data, result, container)
        await renderDomPage(doc, summaryDom)
        container.removeChild(summaryDom)

        pageNum++
        progress.value = Math.round((pageNum / totalPages) * 100)
        await yieldToMain()

        // ====== Breakdown Pages ======
        const uniqueCargoIds = [...new Set(result.placedCargos.map((p) => p.cargoId))]
        for (let i = 0; i < uniqueCargoIds.length; i += 4) {
          doc.addPage()

          const breakdownDom = buildBreakdownDom(data, result, uniqueCargoIds, i, container)
          await renderDomPage(doc, breakdownDom)
          container.removeChild(breakdownDom)

          pageNum++
          progress.value = Math.round((Math.min(pageNum, totalPages) / totalPages) * 100)
          await yieldToMain()
        }
      }

      doc.save(`Equipment-Packing-Report-${data.referenceNo || 'report'}.pdf`)
    } finally {
      document.body.removeChild(container)
      isExporting.value = false
      progress.value = 100
    }
  }

  return { exportToPdf, isExporting, progress }
}

async function renderDomPage(doc: jsPDF, dom: HTMLDivElement) {
  // Ensure all images are loaded before capturing
  const images = dom.querySelectorAll('img')
  await Promise.all(
    Array.from(images).map(
      (img) =>
        new Promise<void>((resolve) => {
          if (img.complete) {
            resolve()
          } else {
            img.onload = () => resolve()
            img.onerror = () => resolve()
          }
        }),
    ),
  )

  const canvas = await html2canvas(dom, {
    scale: 2,
    useCORS: true,
    backgroundColor: '#ffffff',
    width: 794,
    height: 1123,
    logging: false,
  })
  doc.addImage(canvas.toDataURL('image/jpeg', 0.92), 'JPEG', 0, 0, 210, 297)
}

function createPageBase(): HTMLDivElement {
  const div = document.createElement('div')
  div.style.cssText = `
    width: 794px;
    height: 1123px;
    background: white;
    padding: 30px;
    box-sizing: border-box;
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "Microsoft YaHei", "PingFang SC", "Hiragino Sans GB", sans-serif;
    font-size: 12px;
    color: #333;
    line-height: 1.4;
    position: relative;
    overflow: hidden;
  `
  return div
}

function buildSummaryDom(
  data: PdfExportData,
  result: PdfResult,
  container: HTMLDivElement,
): HTMLDivElement {
  const page = createPageBase()

  // Header
  const header = document.createElement('div')
  header.style.cssText = 'display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;'
  header.innerHTML = `
    <h1 style="margin:0;font-size:22px;color:#000;font-weight:bold;">设备装箱报告</h1>
    <div style="text-align:right;">
      <div style="font-size:14px;font-weight:bold;color:#555;">LIDA</div>
      <div style="margin-top:6px;">
        <span style="display:inline-block;width:10px;height:10px;border-radius:50%;background:#dc3545;margin-right:5px;"></span>
        <span style="display:inline-block;width:10px;height:10px;border-radius:50%;background:#28a745;margin-right:5px;"></span>
        <span style="display:inline-block;width:10px;height:10px;border-radius:50%;background:#007bff;"></span>
      </div>
    </div>
  `
  page.appendChild(header)

  // Description
  const desc = document.createElement('div')
  desc.style.cssText = 'text-align:center;color:#333;margin:12px 0 16px;font-size:13px;'
  desc.textContent = `以下货物将装载于 1 * ${result.equipmentName} # ${result.containerIndex + 1}，参考编号: ${data.referenceNo || ''}`
  page.appendChild(desc)

  // Table
  const tableRows = buildTableBody(result, data.cargos)
  const tableHtml = buildTableHtml(tableRows)
  const tableWrapper = document.createElement('div')
  tableWrapper.innerHTML = tableHtml
  page.appendChild(tableWrapper)

  // 3D full view
  const equip: Equipment = {
    length: result.equipmentDimensions.length,
    width: result.equipmentDimensions.width,
    height: result.equipmentDimensions.height,
    name: result.equipmentName,
  }
  const cargos: PlacedCargo[] = result.placedCargos.map((p) => ({
    cargoId: p.cargoId,
    cargoName: p.cargoName,
    posX: p.posX,
    posY: p.posY,
    posZ: p.posZ,
    length: p.length,
    width: p.width,
    height: p.height,
    color: p.color || '#4A90D9',
  }))

  const fullViewCanvas = renderIsometric({
    width: 1400,
    height: 950,
    equipment: equip,
    cargos,
    showDimensions: true,
  })
  const img = document.createElement('img')
  img.src = fullViewCanvas.toDataURL('image/jpeg', 0.85)
  img.style.cssText = 'width:100%;margin-top:12px;display:block;'
  page.appendChild(img)

  // Footer
  const footer = document.createElement('div')
  footer.style.cssText =
    'position:absolute;bottom:20px;left:30px;right:30px;text-align:center;font-size:10px;color:#888;'
  const now = new Date()
  const dateStr = `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
  footer.textContent = `第 ${result.containerIndex + 1} 页 / ${dateStr}`
  page.appendChild(footer)

  container.appendChild(page)
  return page
}

function buildBreakdownDom(
  data: PdfExportData,
  result: PdfResult,
  uniqueCargoIds: string[],
  startIndex: number,
  container: HTMLDivElement,
): HTMLDivElement {
  const page = createPageBase()

  // Header
  const header = document.createElement('div')
  header.style.cssText = 'display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;'
  header.innerHTML = `
    <h1 style="margin:0;font-size:22px;color:#000;font-weight:bold;">设备装箱报告</h1>
    <div style="text-align:right;">
      <div style="font-size:14px;font-weight:bold;color:#555;">LIDA</div>
    </div>
  `
  page.appendChild(header)

  const equip: Equipment = {
    length: result.equipmentDimensions.length,
    width: result.equipmentDimensions.width,
    height: result.equipmentDimensions.height,
    name: result.equipmentName,
  }
  const allCargos: PlacedCargo[] = result.placedCargos.map((p) => ({
    cargoId: p.cargoId,
    cargoName: p.cargoName,
    posX: p.posX,
    posY: p.posY,
    posZ: p.posZ,
    length: p.length,
    width: p.width,
    height: p.height,
    color: p.color || '#4A90D9',
  }))

  const grid = document.createElement('div')
  grid.style.cssText =
    'display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:10px;'

  for (let i = startIndex; i < Math.min(startIndex + 4, uniqueCargoIds.length); i++) {
    const cargoId = uniqueCargoIds[i]
    const cargo = data.cargos.find((c) => c.id === cargoId)
    if (!cargo) continue

    const cell = document.createElement('div')
    cell.style.cssText = 'border:1px solid #ccc;padding:6px;box-sizing:border-box;'

    const filteredCargos = allCargos.filter((c) => c.cargoId === cargoId)
    const breakdownCanvas = renderIsometric({
      width: 1400,
      height: 950,
      equipment: equip,
      cargos: filteredCargos,
      showDimensions: false,
    })
    const img = document.createElement('img')
    img.src = breakdownCanvas.toDataURL('image/jpeg', 0.85)
    img.style.cssText = 'width:100%;display:block;'
    cell.appendChild(img)

    const label = document.createElement('div')
    label.textContent = cargo.name || cargoId
    label.style.cssText = 'font-weight:bold;margin-top:6px;font-size:12px;'
    cell.appendChild(label)

    grid.appendChild(cell)
  }

  page.appendChild(grid)
  container.appendChild(page)
  return page
}

function buildTableHtml(rows: any[][]): string {
  let html =
    '<table style="width:100%;border-collapse:collapse;margin-top:8px;font-size:11px;">'
  html += '<thead><tr style="background:#f0f0f0;">'
  const headers = ['货物名称', '长度', '宽度', '高度', '总重量', '数量', '颜色']
  for (const h of headers) {
    html += `<th style="border:1px solid #ccc;padding:5px 6px;font-weight:bold;text-align:left;">${h}</th>`
  }
  html += '</tr></thead><tbody>'

  for (const row of rows) {
    if (typeof row[0] === 'object' && row[0].colSpan) {
      // Total row
      html += `<tr>
        <td colspan="4" style="border:1px solid #ccc;padding:5px 6px;font-weight:bold;">${row[0].content}</td>
        <td style="border:1px solid #ccc;padding:5px 6px;text-align:right;font-weight:bold;">${row[4]?.content || ''}</td>
        <td style="border:1px solid #ccc;padding:5px 6px;text-align:center;font-weight:bold;">${row[5]?.content || ''}</td>
        <td style="border:1px solid #ccc;padding:5px 6px;"></td>
      </tr>`
    } else {
      // Normal row
      const colorCell = row[6]
      const bgColor = colorCell?.styles?.fillColor
        ? `rgb(${colorCell.styles.fillColor.join(',')})`
        : 'transparent'
      html += `<tr>
        <td style="border:1px solid #ccc;padding:5px 6px;">${row[0]}</td>
        <td style="border:1px solid #ccc;padding:5px 6px;text-align:right;">${row[1]}</td>
        <td style="border:1px solid #ccc;padding:5px 6px;text-align:right;">${row[2]}</td>
        <td style="border:1px solid #ccc;padding:5px 6px;text-align:right;">${row[3]}</td>
        <td style="border:1px solid #ccc;padding:5px 6px;text-align:right;">${row[4]}</td>
        <td style="border:1px solid #ccc;padding:5px 6px;text-align:center;">${row[5]}</td>
        <td style="border:1px solid #ccc;padding:5px 6px;background:${bgColor};"></td>
      </tr>`
    }
  }

  html += '</tbody></table>'
  return html
}

function buildTableBody(result: PdfResult, allCargos: PdfCargo[]): any[][] {
  const groups: Record<string, PdfPlacedCargo[]> = {}
  for (const p of result.placedCargos) {
    if (!groups[p.cargoId]) groups[p.cargoId] = []
    groups[p.cargoId].push(p)
  }

  const rows: any[][] = []

  for (const cargoId of Object.keys(groups)) {
    const group = groups[cargoId]
    const cargo = allCargos.find((c) => c.id === cargoId)
    if (!cargo) continue

    const placedCount = group.length
    const totalCount = cargo.quantity || placedCount
    const totalWeight = group.reduce((sum, p) => sum + (p.weight || 0), 0)

    rows.push([
      cargo.name || cargoId,
      `${cargo.length.toFixed(0)} cm`,
      `${cargo.width.toFixed(0)} cm`,
      `${cargo.height.toFixed(0)} cm`,
      `${totalWeight.toFixed(0)} kg`,
      `${placedCount} / ${totalCount}`,
      { content: '', styles: { fillColor: hexToRgbArray(cargo.color || '#4A90D9') } },
    ])
  }

  rows.push([
    {
      content: `合计: ${result.totalVolumeCbm.toFixed(3)} 立方米 / 使用长度 ${result.floorLengthUsed.toFixed(0)} 厘米`,
      colSpan: 4,
      styles: { halign: 'left', fontStyle: 'bold' },
    },
    '',
    '',
    '',
    { content: `${result.totalWeightKg.toFixed(0)} kg`, styles: { halign: 'right', fontStyle: 'bold' } },
    { content: `${result.totalPieces}`, styles: { halign: 'center', fontStyle: 'bold' } },
    { content: '', styles: {} },
  ])

  return rows
}

function hexToRgbArray(hex: string): [number, number, number] {
  const clean = hex.replace('#', '')
  const bigint = parseInt(clean, 16)
  const r = (bigint >> 16) & 255
  const g = (bigint >> 8) & 255
  const b = bigint & 255
  return [r, g, b]
}

function yieldToMain(): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, 0))
}
