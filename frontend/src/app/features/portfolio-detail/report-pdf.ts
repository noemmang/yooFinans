import { jsPDF } from 'jspdf';
import { autoTable } from 'jspdf-autotable';
import { ReportSection } from './report-content';

const MARGIN = 14;

// Dibuja las secciones en un A4 vertical, con salto de página automático y número de página
export function reportPdf(title: string, subtitle: string, sections: ReportSection[]): jsPDF {
  const doc = new jsPDF();
  const width = doc.internal.pageSize.getWidth() - MARGIN * 2;
  const bottom = doc.internal.pageSize.getHeight() - MARGIN;
  let y = MARGIN + 4;

  // Escribe texto ajustado al ancho; si no caben él y el espacio pedido, pasa a otra página
  const write = (text: string, size: number, bold = false, keep = 0) => {
    doc.setFont('helvetica', bold ? 'bold' : 'normal').setFontSize(size);
    const lines: string[] = doc.splitTextToSize(text, width);
    const height = lines.length * size * 0.45;
    if (y + height + keep > bottom) {
      doc.addPage();
      y = MARGIN + 4;
    }
    doc.text(lines, MARGIN, y);
    y += height + 2;
  };

  write(title, 16, true);
  write(subtitle, 9);
  for (const section of sections) {
    y += 4;
    // El título no se queda solo al pie de una página
    if (section.title) write(section.title, 12, true, 25);
    for (const table of section.tables) {
      autoTable(doc, {
        startY: y,
        margin: { left: MARGIN, right: MARGIN },
        head: table.head.length ? [table.head] : undefined,
        body: table.body,
        theme: 'striped',
        rowPageBreak: 'avoid',
        columnStyles: table.dated ? { 0: { cellWidth: 20 } } : {},
        styles: { fontSize: 8, cellPadding: 1.5, overflow: 'linebreak' },
        headStyles: { fillColor: [60, 40, 28] },
        didParseCell: (cell) => {
          if (cell.column.index >= table.numericFrom) cell.cell.styles.halign = 'right';
        },
      });
      y = (doc as jsPDF & { lastAutoTable: { finalY: number } }).lastAutoTable.finalY + 6;
    }
    for (const note of section.notes) write(note, 9);
  }

  const pages = doc.getNumberOfPages();
  for (let page = 1; page <= pages; page++) {
    doc.setPage(page).setFont('helvetica', 'normal').setFontSize(8);
    doc.text(`${page} / ${pages}`, MARGIN + width, bottom + 7, { align: 'right' });
  }
  return doc;
}
