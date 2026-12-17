import { describe, expect, it } from 'vitest';
import {
  buildDocxBytes,
  buildXlsxBytes,
  ExportTableDocument,
} from './document-export.util';

describe('Document Export Engine (.xlsx & .docx OOXML)', () => {
  const sampleDoc: ExportTableDocument = {
    fileName: 'orders-report',
    title: 'تقرير الطلبات',
    subtitle: '2026-12-15',
    locale: 'ar',
    columns: [
      { header: 'رقم الطلب' },
      { header: 'العميل' },
      { header: 'الإجمالي', numeric: true },
    ],
    rows: [['ORD-1001', 'وائل النجومي', 2239.86]],
  };

  it('builds a valid PKZIP OOXML .xlsx archive with Arabic RTL sheetView', () => {
    const bytes = buildXlsxBytes(sampleDoc);
    // PKZIP local file header magic bytes: 0x50, 0x4B, 0x03, 0x04
    expect(bytes[0]).toBe(0x50);
    expect(bytes[1]).toBe(0x4b);
    expect(bytes[2]).toBe(0x03);
    expect(bytes[3]).toBe(0x04);

    const decoded = new TextDecoder().decode(bytes);
    expect(decoded).toContain('xl/worksheets/sheet1.xml');
    expect(decoded).toContain('rightToLeft="1"');
    expect(decoded).toContain('وائل النجومي');
    expect(decoded).toContain('<v>2239.86</v>');
  });

  it('builds a valid PKZIP OOXML .docx archive with RTL WordprocessingML table', () => {
    const bytes = buildDocxBytes(sampleDoc);
    expect(bytes[0]).toBe(0x50);
    expect(bytes[1]).toBe(0x4b);

    const decoded = new TextDecoder().decode(bytes);
    expect(decoded).toContain('word/document.xml');
    expect(decoded).toContain('<w:bidiVisual/>');
    expect(decoded).toContain('تقرير الطلبات');
    expect(decoded).toContain('ORD-1001');
  });
});