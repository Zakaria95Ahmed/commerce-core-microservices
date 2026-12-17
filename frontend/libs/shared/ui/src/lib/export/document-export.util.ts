export interface ExportTableColumn {
  readonly header: string;
  readonly numeric?: boolean;
}

export interface ExportTableDocument {
  readonly fileName: string;
  readonly title: string;
  readonly subtitle?: string;
  readonly locale: 'ar' | 'en';
  readonly columns: readonly ExportTableColumn[];
  readonly rows: readonly (readonly (string | number | boolean | null | undefined)[])[];
}

export interface PrintableInvoiceItem {
  readonly name: string;
  readonly sku?: string | null;
  readonly quantity: number;
  readonly unitPriceFormatted?: string;
  readonly lineTotalFormatted: string;
}

export interface PrintableInvoiceData {
  readonly locale: 'ar' | 'en';
  readonly storeName: string;
  readonly storePhone?: string;
  readonly storeEmail?: string;
  readonly orderNumber: string;
  readonly trackingCode: string;
  readonly issuedAt: string;
  readonly orderStatusLabel: string;
  readonly paymentMethodLabel: string;
  readonly paymentStatusLabel: string;
  readonly paymentReference?: string | null;
  readonly customerName: string;
  readonly customerEmail: string;
  readonly customerPhone: string;
  readonly shippingCity?: string | null;
  readonly shippingAddress?: string | null;
  readonly shippingNotes?: string | null;
  readonly items: readonly PrintableInvoiceItem[];
  readonly subtotalFormatted?: string;
  readonly discountFormatted?: string | null;
  readonly shippingFormatted?: string;
  readonly taxFormatted?: string;
  readonly totalFormatted: string;
}

// ---------- XML & HTML Escaping ----------
function escapeXml(value: unknown): string {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&apos;');
}

function escapeHtml(value: unknown): string {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}

// ---------- Pure-TS PKZIP Builder (STORE + IEEE CRC32) for Genuine .xlsx & .docx ----------
const CRC32_TABLE: Uint32Array = (() => {
  const table = new Uint32Array(256);
  for (let i = 0; i < 256; i++) {
    let c = i;
    for (let k = 0; k < 8; k++) {
      c = (c & 1) !== 0 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    }
    table[i] = c >>> 0;
  }
  return table;
})();

function crc32(bytes: Uint8Array): number {
  let crc = 0xffffffff;
  for (let i = 0; i < bytes.length; i++) {
    crc = CRC32_TABLE[(crc ^ bytes[i]) & 0xff] ^ (crc >>> 8);
  }
  return (crc ^ 0xffffffff) >>> 0;
}

interface ZipEntryInput {
  readonly path: string;
  readonly content: string;
}

export function buildZipArchive(entries: readonly ZipEntryInput[]): Uint8Array {
  const encoder = new TextEncoder();
  const localParts: Uint8Array[] = [];
  const centralParts: Uint8Array[] = [];
  let offset = 0;

  for (const entry of entries) {
    const nameBytes = encoder.encode(entry.path);
    const dataBytes = encoder.encode(entry.content);
    const checksum = crc32(dataBytes);

    const localHeader = new Uint8Array(30 + nameBytes.length);
    const lv = new DataView(localHeader.buffer);
    lv.setUint32(0, 0x04034b50, true);
    lv.setUint16(4, 20, true);
    lv.setUint16(6, 0x0800, true);
    lv.setUint16(8, 0, true);
    lv.setUint16(10, 0, true);
    lv.setUint16(12, 0, true);
    lv.setUint32(14, checksum, true);
    lv.setUint32(18, dataBytes.length, true);
    lv.setUint32(22, dataBytes.length, true);
    lv.setUint16(26, nameBytes.length, true);
    lv.setUint16(28, 0, true);
    localHeader.set(nameBytes, 30);

    const centralHeader = new Uint8Array(46 + nameBytes.length);
    const cv = new DataView(centralHeader.buffer);
    cv.setUint32(0, 0x02014b50, true);
    cv.setUint16(4, 20, true);
    cv.setUint16(6, 20, true);
    cv.setUint16(8, 0x0800, true);
    cv.setUint16(10, 0, true);
    cv.setUint16(12, 0, true);
    cv.setUint16(14, 0, true);
    cv.setUint32(16, checksum, true);
    cv.setUint32(20, dataBytes.length, true);
    cv.setUint32(24, dataBytes.length, true);
    cv.setUint16(28, nameBytes.length, true);
    cv.setUint16(30, 0, true);
    cv.setUint16(32, 0, true);
    cv.setUint16(34, 0, true);
    cv.setUint16(36, 0, true);
    cv.setUint32(38, 0, true);
    cv.setUint32(42, offset, true);
    centralHeader.set(nameBytes, 46);

    localParts.push(localHeader, dataBytes);
    centralParts.push(centralHeader);
    offset += localHeader.length + dataBytes.length;
  }

  const centralSize = centralParts.reduce((sum, part) => sum + part.length, 0);
  const eocd = new Uint8Array(22);
  const ev = new DataView(eocd.buffer);
  ev.setUint32(0, 0x06054b50, true);
  ev.setUint16(4, 0, true);
  ev.setUint16(6, 0, true);
  ev.setUint16(8, entries.length, true);
  ev.setUint16(10, entries.length, true);
  ev.setUint32(12, centralSize, true);
  ev.setUint32(16, offset, true);
  ev.setUint16(20, 0, true);

  const totalLength = offset + centralSize + eocd.length;
  const output = new Uint8Array(totalLength);
  let cursor = 0;
  for (const part of [...localParts, ...centralParts, eocd]) {
    output.set(part, cursor);
    cursor += part.length;
  }
  return output;
}

function triggerDownload(blob: Blob, filename: string): void {
  if (typeof document === 'undefined' || typeof URL === 'undefined') {
    return;
  }
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function toExcelColName(oneBasedIndex: number): string {
  let n = oneBasedIndex;
  let name = '';
  while (n > 0) {
    const rem = (n - 1) % 26;
    name = String.fromCharCode(65 + rem) + name;
    n = Math.floor((n - 1) / 26);
  }
  return name;
}

// =========================================================
// 1. Export CSV (UTF-8 BOM)
// =========================================================
export function exportTableToCsv(doc: ExportTableDocument): void {
  const esc = (v: unknown): string => `"${String(v ?? '').replaceAll('"', '""')}"`;
  const lines = [
    doc.columns.map((c) => esc(c.header)).join(','),
    ...doc.rows.map((row) => row.map(esc).join(',')),
  ];
  const blob = new Blob(['\uFEFF' + lines.join('\r\n')], {
    type: 'text/csv;charset=utf-8;',
  });
  triggerDownload(blob, `${doc.fileName}.csv`);
}

// =========================================================
// 2. Export Genuine Excel (.xlsx)
// =========================================================
export function buildXlsxBytes(doc: ExportTableDocument): Uint8Array {
  const isRtl = doc.locale === 'ar';
  const colCount = Math.max(1, doc.columns.length);

  const colsXml = doc.columns
    .map((col, idx) => {
      const maxLen = Math.max(
        col.header.length,
        ...doc.rows.map((r) => String(r[idx] ?? '').length)
      );
      const width = Math.min(48, Math.max(14, maxLen + 4));
      return `<col min="${idx + 1}" max="${idx + 1}" width="${width}" customWidth="1"/>`;
    })
    .join('');

  const headerCells = doc.columns
    .map(
      (col, idx) =>
        `<c r="${toExcelColName(idx + 1)}1" t="inlineStr" s="1"><is><t xml:space="preserve">${escapeXml(col.header)}</t></is></c>`
    )
    .join('');

  const bodyRows = doc.rows
    .map((row, rowIdx) => {
      const excelRowNum = rowIdx + 2;
      const cells = row
        .map((val, colIdx) => {
          const ref = `${toExcelColName(colIdx + 1)}${excelRowNum}`;
          if (typeof val === 'number' && Number.isFinite(val)) {
            return `<c r="${ref}" t="n"><v>${val}</v></c>`;
          }
          return `<c r="${ref}" t="inlineStr"><is><t xml:space="preserve">${escapeXml(val)}</t></is></c>`;
        })
        .join('');
      return `<row r="${excelRowNum}">${cells}</row>`;
    })
    .join('');

  const sheetXml =
    `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">` +
    `<sheetViews><sheetView tabSelected="1"${isRtl ? ' rightToLeft="1"' : ''} workbookViewId="0"/></sheetViews>` +
    `<sheetFormatPr defaultRowHeight="20"/>` +
    `<cols>${colsXml}</cols>` +
    `<sheetData><row r="1" ht="24" customHeight="1">${headerCells}</row>${bodyRows}</sheetData>` +
    `<autoFilter ref="A1:${toExcelColName(colCount)}${doc.rows.length + 1}"/>` +
    `</worksheet>`;

  const stylesXml =
    `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">` +
    `<fonts count="2">` +
    `<font><sz val="11"/><name val="Calibri"/></font>` +
    `<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>` +
    `</fonts>` +
    `<fills count="3">` +
    `<fill><patternFill patternType="none"/></fill>` +
    `<fill><patternFill patternType="gray125"/></fill>` +
    `<fill><patternFill patternType="solid"><fgColor rgb="FF373F50"/><bgColor indexed="64"/></patternFill></fill>` +
    `</fills>` +
    `<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>` +
    `<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>` +
    `<cellXfs count="2">` +
    `<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>` +
    `<xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center"/></xf>` +
    `</cellXfs>` +
    `</styleSheet>`;

  const workbookXml =
    `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">` +
    `<sheets><sheet name="Report" sheetId="1" r:id="rId1"/></sheets>` +
    `</workbook>`;

  const wbRelsXml =
    `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">` +
    `<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>` +
    `<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>` +
    `</Relationships>`;

  const rootRelsXml =
    `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">` +
    `<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>` +
    `</Relationships>`;

  const contentTypesXml =
    `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">` +
    `<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>` +
    `<Default Extension="xml" ContentType="application/xml"/>` +
    `<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>` +
    `<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>` +
    `<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>` +
    `</Types>`;

  return buildZipArchive([
    { path: '[Content_Types].xml', content: contentTypesXml },
    { path: '_rels/.rels', content: rootRelsXml },
    { path: 'xl/workbook.xml', content: workbookXml },
    { path: 'xl/_rels/workbook.xml.rels', content: wbRelsXml },
    { path: 'xl/styles.xml', content: stylesXml },
    { path: 'xl/worksheets/sheet1.xml', content: sheetXml },
  ]);
}

export function exportTableToXlsx(doc: ExportTableDocument): void {
  const bytes = buildXlsxBytes(doc);
  const blob = new Blob([bytes.buffer as ArrayBuffer], {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  });
  triggerDownload(blob, `${doc.fileName}.xlsx`);
}

// =========================================================
// 3. Export Genuine Word (.docx)
// =========================================================
export function buildDocxBytes(doc: ExportTableDocument): Uint8Array {
  const isRtl = doc.locale === 'ar';
  const bidiPPr = isRtl ? '<w:bidi/>' : '';
  const rtlRPr = isRtl ? '<w:rtl/>' : '';
  const alignVal = isRtl ? 'right' : 'left';

  const makeCell = (text: unknown, isHeader: boolean, shaded: boolean): string => {
    const fill = isHeader ? '373F50' : shaded ? 'F6F9FC' : 'FFFFFF';
    const color = isHeader ? '<w:color w:val="FFFFFF"/><w:b/>' : '<w:color w:val="373F50"/>';
    return (
      `<w:tc>` +
      `<w:tcPr><w:shd w:val="clear" w:color="auto" w:fill="${fill}"/>` +
      `<w:tcMar><w:top w:w="90" w:type="dxa"/><w:bottom w:w="90" w:type="dxa"/><w:start w:w="110" w:type="dxa"/><w:end w:w="110" w:type="dxa"/></w:tcMar>` +
      `</w:tcPr>` +
      `<w:p><w:pPr>${bidiPPr}<w:jc w:val="${alignVal}"/></w:pPr>` +
      `<w:r><w:rPr>${rtlRPr}${color}<w:sz w:val="19"/></w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r></w:p>` +
      `</w:tc>`
    );
  };

  const headerRow = `<w:tr><w:trPr><w:tblHeader/></w:trPr>${doc.columns.map((c) => makeCell(c.header, true, false)).join('')}</w:tr>`;
  const bodyRows = doc.rows
    .map((row, idx) => `<w:tr>${row.map((val) => makeCell(val, false, idx % 2 === 1)).join('')}</w:tr>`)
    .join('');

  const subtitleXml = doc.subtitle
    ? `<w:p><w:pPr>${bidiPPr}<w:jc w:val="${alignVal}"/><w:spacing w:after="160"/></w:pPr>` +
      `<w:r><w:rPr>${rtlRPr}<w:color w:val="64748B"/><w:sz w:val="18"/></w:rPr><w:t xml:space="preserve">${escapeXml(doc.subtitle)}</w:t></w:r></w:p>`
    : '';

  const documentXml =
    `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">` +
    `<w:body>` +
    `<w:p><w:pPr>${bidiPPr}<w:jc w:val="${alignVal}"/><w:spacing w:after="80"/></w:pPr>` +
    `<w:r><w:rPr>${rtlRPr}<w:b/><w:color w:val="373F50"/><w:sz w:val="30"/></w:rPr><w:t xml:space="preserve">${escapeXml(doc.title)}</w:t></w:r></w:p>` +
    subtitleXml +
    `<w:tbl>` +
    `<w:tblPr>` +
    `<w:tblW w:w="5000" w:type="pct"/>` +
    `${isRtl ? '<w:bidiVisual/>' : ''}` +
    `<w:tblBorders>` +
    `<w:top w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>` +
    `<w:bottom w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>` +
    `<w:insideH w:val="single" w:sz="4" w:space="0" w:color="E2E8F0"/>` +
    `<w:insideV w:val="single" w:sz="4" w:space="0" w:color="E2E8F0"/>` +
    `<w:start w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>` +
    `<w:end w:val="single" w:sz="6" w:space="0" w:color="CBD5E1"/>` +
    `</w:tblBorders>` +
    `</w:tblPr>` +
    headerRow +
    bodyRows +
    `</w:tbl>` +
    `<w:sectPr><w:pgSz w:w="16838" w:h="11906" w:orient="landscape"/><w:pgMar w:top="720" w:bottom="720" w:left="720" w:right="720"/></w:sectPr>` +
    `</w:body></w:document>`;

  const rootRelsXml =
    `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">` +
    `<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>` +
    `</Relationships>`;

  const contentTypesXml =
    `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">` +
    `<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>` +
    `<Default Extension="xml" ContentType="application/xml"/>` +
    `<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>` +
    `</Types>`;

  return buildZipArchive([
    { path: '[Content_Types].xml', content: contentTypesXml },
    { path: '_rels/.rels', content: rootRelsXml },
    { path: 'word/document.xml', content: documentXml },
  ]);
}

export function exportTableToDocx(doc: ExportTableDocument): void {
  const bytes = buildDocxBytes(doc);
  const blob = new Blob([bytes.buffer as ArrayBuffer], {
    type: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  });
  triggerDownload(blob, `${doc.fileName}.docx`);
}

// =========================================================
// 4. Hidden-Iframe Vector Print-to-PDF Engine (Zero Popup Blockers, Perfect Arabic RTL)
// =========================================================
function printHtmlDocument(html: string): void {
  if (typeof document === 'undefined') {
    return;
  }
  const iframe = document.createElement('iframe');
  iframe.setAttribute('aria-hidden', 'true');
  iframe.style.position = 'fixed';
  iframe.style.width = '0';
  iframe.style.height = '0';
  iframe.style.border = '0';
  iframe.style.opacity = '0';
  document.body.appendChild(iframe);

  const frameDoc = iframe.contentWindow?.document;
  if (!frameDoc || !iframe.contentWindow) {
    iframe.remove();
    return;
  }

  frameDoc.open();
  frameDoc.write(html);
  frameDoc.close();

  const triggerPrint = (): void => {
    iframe.contentWindow?.focus();
    iframe.contentWindow?.print();
    setTimeout(() => iframe.remove(), 1500);
  };

  setTimeout(triggerPrint, 250);
}

export function exportTableToPdf(doc: ExportTableDocument): void {
  const dir = doc.locale === 'ar' ? 'rtl' : 'ltr';
  const lang = doc.locale;
  const heads = doc.columns.map((c) => `<th>${escapeHtml(c.header)}</th>`).join('');
  const rowsHtml = doc.rows
    .map(
      (row) =>
        `<tr>${row
          .map((val, idx) => `<td class="${doc.columns[idx]?.numeric ? 'num' : ''}">${escapeHtml(val)}</td>`)
          .join('')}</tr>`
    )
    .join('');

  const html = `<!doctype html>
<html lang="${lang}" dir="${dir}">
<head>
<meta charset="utf-8" />
<title>${escapeHtml(doc.title)}</title>
<style>
  @page { size: A4 landscape; margin: 12mm; }
  * { box-sizing: border-box; }
  body {
    font-family: 'Cairo', 'Segoe UI', Tahoma, Arial, sans-serif;
    color: #2b3445;
    margin: 0;
    padding: 0;
    background: #ffffff;
  }
  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    border-bottom: 3px solid #fe696a;
    padding-bottom: 10px;
    margin-bottom: 16px;
  }
  h1 { margin: 0; font-size: 18px; color: #373f50; }
  .sub { margin: 4px 0 0; font-size: 11px; color: #64748b; }
  table { width: 100%; border-collapse: collapse; font-size: 11px; }
  thead th {
    background: #373f50;
    color: #ffffff;
    text-align: start;
    padding: 8px 10px;
    font-weight: 700;
    border: 1px solid #373f50;
  }
  tbody td {
    padding: 7px 10px;
    border: 1px solid #e2e8f0;
    text-align: start;
    vertical-align: middle;
  }
  tbody tr:nth-child(even) { background: #f8fafc; }
  .num { unicode-bidi: isolate; font-variant-numeric: tabular-nums; font-weight: 600; }
</style>
</head>
<body>
  <div class="header">
    <div>
      <h1>${escapeHtml(doc.title)}</h1>
      ${doc.subtitle ? `<p class="sub">${escapeHtml(doc.subtitle)}</p>` : ''}
    </div>
    <div class="sub num">${escapeHtml(new Date().toISOString().slice(0, 10))}</div>
  </div>
  <table>
    <thead><tr>${heads}</tr></thead>
    <tbody>${rowsHtml}</tbody>
  </table>
</body>
</html>`;

  printHtmlDocument(html);
}

// =========================================================
// 5. Professional Formatted A4 Payment Invoice (PDF)
// =========================================================
export function printInvoicePdf(inv: PrintableInvoiceData): void {
  const isAr = inv.locale === 'ar';
  const dir = isAr ? 'rtl' : 'ltr';

  const itemsHtml = inv.items
    .map(
      (item, idx) => `
      <tr>
        <td class="num">${idx + 1}</td>
        <td>
          <strong>${escapeHtml(item.name)}</strong>
          ${item.sku ? `<div class="muted num">${escapeHtml(item.sku)}</div>` : ''}
        </td>
        <td class="num center">${item.quantity}</td>
        ${item.unitPriceFormatted ? `<td class="num end">${escapeHtml(item.unitPriceFormatted)}</td>` : ''}
        <td class="num end"><strong>${escapeHtml(item.lineTotalFormatted)}</strong></td>
      </tr>`
    )
    .join('');

  const hasUnitPrice = inv.items.some((i) => Boolean(i.unitPriceFormatted));

  const html = `<!doctype html>
<html lang="${inv.locale}" dir="${dir}">
<head>
<meta charset="utf-8" />
<title>${isAr ? 'فاتورة الدفع' : 'Payment Invoice'} — ${escapeHtml(inv.orderNumber)}</title>
<style>
  @page { size: A4 portrait; margin: 14mm; }
  * { box-sizing: border-box; }
  body {
    font-family: 'Cairo', 'Segoe UI', Tahoma, Arial, sans-serif;
    color: #2b3445;
    margin: 0;
    padding: 0;
    background: #ffffff;
    font-size: 12px;
    line-height: 1.55;
  }
  .banner {
    background: #373f50;
    color: #ffffff;
    padding: 20px 24px;
    border-radius: 10px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    border-bottom: 4px solid #fe696a;
  }
  .brand { font-size: 20px; font-weight: 800; margin: 0; }
  .brand-meta { font-size: 11px; color: #cbd5e1; margin-top: 4px; }
  .inv-title { text-align: end; }
  .inv-title h2 { margin: 0; font-size: 18px; color: #fe696a; letter-spacing: 0.5px; }
  .inv-title .meta { font-size: 11px; color: #e2e8f0; margin-top: 4px; }
  .grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 16px;
    margin-top: 18px;
  }
  .box {
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    padding: 14px 16px;
    background: #f8fafc;
  }
  .box h3 {
    margin: 0 0 8px;
    font-size: 12px;
    color: #373f50;
    border-bottom: 1px solid #e2e8f0;
    padding-bottom: 6px;
  }
  .box p { margin: 3px 0; font-size: 11.5px; }
  .badge {
    display: inline-block;
    padding: 2px 9px;
    border-radius: 999px;
    background: #42d697;
    color: #ffffff;
    font-weight: 700;
    font-size: 10.5px;
  }
  table { width: 100%; border-collapse: collapse; margin-top: 20px; font-size: 11.5px; }
  thead th {
    background: #373f50;
    color: #ffffff;
    padding: 9px 10px;
    text-align: start;
    font-weight: 700;
  }
  tbody td {
    padding: 9px 10px;
    border-bottom: 1px solid #e2e8f0;
    vertical-align: top;
  }
  tbody tr:nth-child(even) { background: #f8fafc; }
  .totals-wrap {
    display: flex;
    justify-content: flex-end;
    margin-top: 18px;
  }
  .totals {
    width: 280px;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    padding: 12px 16px;
    background: #f8fafc;
  }
  .tot-row {
    display: flex;
    justify-content: space-between;
    padding: 4px 0;
    font-size: 12px;
  }
  .tot-grand {
    border-top: 2px solid #373f50;
    margin-top: 6px;
    padding-top: 8px;
    font-size: 15px;
    font-weight: 800;
    color: #fe696a;
  }
  .footer {
    margin-top: 28px;
    padding-top: 12px;
    border-top: 1px dashed #cbd5e1;
    display: flex;
    justify-content: space-between;
    font-size: 10.5px;
    color: #64748b;
  }
  .num { unicode-bidi: isolate; font-variant-numeric: tabular-nums; }
  .center { text-align: center !important; }
  .end { text-align: end !important; }
  .muted { color: #64748b; font-size: 10.5px; }
</style>
</head>
<body>
  <header class="banner">
    <div>
      <h1 class="brand">${escapeHtml(inv.storeName)}</h1>
      <div class="brand-meta">
        ${inv.storePhone ? `<span dir="ltr" class="num">${escapeHtml(inv.storePhone)}</span>` : ''}
        ${inv.storePhone && inv.storeEmail ? ' &bull; ' : ''}
        ${inv.storeEmail ? `<span>${escapeHtml(inv.storeEmail)}</span>` : ''}
      </div>
    </div>
    <div class="inv-title">
      <h2>${isAr ? 'فاتورة الدفع والطلب' : 'PAYMENT INVOICE'}</h2>
      <div class="meta num">${isAr ? 'رقم الفاتورة:' : 'Invoice #:'} <strong>${escapeHtml(inv.orderNumber)}</strong></div>
      <div class="meta num">${isAr ? 'التاريخ:' : 'Date:'} ${escapeHtml(inv.issuedAt)}</div>
    </div>
  </header>

  <section class="grid">
    <div class="box">
      <h3>${isAr ? 'بيانات العميل والشحن' : 'Customer & Shipping Details'}</h3>
      <p><strong>${escapeHtml(inv.customerName)}</strong></p>
      <p class="num">${escapeHtml(inv.customerEmail)}</p>
      <p dir="ltr" class="num">${escapeHtml(inv.customerPhone)}</p>
      ${inv.shippingCity || inv.shippingAddress ? `<p>${escapeHtml([inv.shippingCity, inv.shippingAddress].filter(Boolean).join(' — '))}</p>` : ''}
      ${inv.shippingNotes ? `<p class="muted">${escapeHtml(inv.shippingNotes)}</p>` : ''}
    </div>

    <div class="box">
      <h3>${isAr ? 'تفاصيل الدفع والتتبع' : 'Payment & Tracking Details'}</h3>
      <p>${isAr ? 'حالة الطلب:' : 'Order Status:'} <span class="badge">${escapeHtml(inv.orderStatusLabel)}</span></p>
      <p>${isAr ? 'وسيلة الدفع:' : 'Payment Method:'} <strong>${escapeHtml(inv.paymentMethodLabel)}</strong></p>
      <p>${isAr ? 'حالة الدفع:' : 'Payment Status:'} <strong>${escapeHtml(inv.paymentStatusLabel)}</strong></p>
      ${inv.paymentReference ? `<p class="num">${isAr ? 'مرجع العملية:' : 'Reference:'} ${escapeHtml(inv.paymentReference)}</p>` : ''}
      <p class="muted num">${isAr ? 'رمز التتبع (UUID):' : 'Tracking UUID:'} ${escapeHtml(inv.trackingCode)}</p>
    </div>
  </section>

  <table>
    <thead>
      <tr>
        <th style="width:42px">#</th>
        <th>${isAr ? 'المنتج' : 'Product'}</th>
        <th class="center" style="width:80px">${isAr ? 'الكمية' : 'Qty'}</th>
        ${hasUnitPrice ? `<th class="end" style="width:120px">${isAr ? 'سعر الوحدة' : 'Unit Price'}</th>` : ''}
        <th class="end" style="width:130px">${isAr ? 'الإجمالي' : 'Line Total'}</th>
      </tr>
    </thead>
    <tbody>${itemsHtml}</tbody>
  </table>

  <div class="totals-wrap">
    <div class="totals">
      ${inv.subtotalFormatted ? `<div class="tot-row"><span>${isAr ? 'المجموع الفرعي' : 'Subtotal'}</span><span class="num">${escapeHtml(inv.subtotalFormatted)}</span></div>` : ''}
      ${inv.discountFormatted ? `<div class="tot-row"><span>${isAr ? 'الخصم' : 'Discount'}</span><span class="num">-${escapeHtml(inv.discountFormatted)}</span></div>` : ''}
      ${inv.shippingFormatted ? `<div class="tot-row"><span>${isAr ? 'الشحن' : 'Shipping'}</span><span class="num">${escapeHtml(inv.shippingFormatted)}</span></div>` : ''}
      ${inv.taxFormatted ? `<div class="tot-row"><span>${isAr ? 'الضريبة (VAT)' : 'Tax (VAT)'}</span><span class="num">${escapeHtml(inv.taxFormatted)}</span></div>` : ''}
      <div class="tot-row tot-grand">
        <span>${isAr ? 'الإجمالي المستحق' : 'Grand Total'}</span>
        <span class="num">${escapeHtml(inv.totalFormatted)}</span>
      </div>
    </div>
  </div>

  <footer class="footer">
    <span>${isAr ? 'شكرًا لتسوقك معنا! هذه فاتورة إلكترونية معتمدة.' : 'Thank you for your purchase! This is an official electronic invoice.'}</span>
    <span class="num">${escapeHtml(inv.orderNumber)}</span>
  </footer>
</body>
</html>`;

  printHtmlDocument(html);
}