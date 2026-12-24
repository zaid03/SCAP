import { Component, HostListener} from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { CommonModule, JsonPipe } from '@angular/common';
import { DatePipe } from '@angular/common';
import { SidebarComponent } from '../sidebar/sidebar.component';

import jsPDF from 'jspdf';
import autoTable from 'jspdf-autotable';
import { environment } from '../../environments/environment';
import * as XLSX from 'xlsx';
import { saveAs } from 'file-saver';

@Component({
  selector: 'app-transpaso-facturas',
  imports: [ CommonModule ,FormsModule, SidebarComponent],
  providers: [DatePipe],
  templateUrl: './transpaso-facturas.component.html',
  styleUrls: ['./transpaso-facturas.component.css']
})
export class TranspasoFacturasComponent {
  //3 dots menu 
  showMenu = false;
  toggleMenu(event: MouseEvent): void {
    event.stopPropagation();
    this.showMenu = !this.showMenu;
  }

  @HostListener('document:click')
  closeMenu(): void {
    this.showMenu = false;
  }

  constructor(private http: HttpClient, private router: Router, private datePipe: DatePipe ) {}

  //global variables
  private entcod: number | null = null;
  private eje: number | null = null;
  cge: string = '';
  facturas: any[] = [];
  page = 0;
  pageSize = 20;
  public Math = Math;
  isLoading: boolean = false;
  facturaSuccess: string = '';
  facturaError: string = '';

  ngOnInit(): void{
    this.limpiarMEssages();
    const entidad = sessionStorage.getItem('Entidad');
    const eje = sessionStorage.getItem('EJERCICIO'); 
    const centroGestor = sessionStorage.getItem('CENTROGESTOR');

    if (entidad) {const parsed = JSON.parse(entidad); this.entcod = parsed.ENTCOD;}
    if (eje) {const parsed = JSON.parse(eje); this.eje = parsed.eje;}
    if (centroGestor) {const parsed = JSON.parse(centroGestor); this.cge = parsed.value;}

    if (!entidad || this.entcod === null || !eje || this.eje === null || this.cge === null) {
      sessionStorage.clear();
      alert('Debes iniciar sesión para acceder a esta página.');
      this.router.navigate(['/login']);
      return;
    }

    this.fetchFacturas();
  }

  //main table functions
  fetchFacturas() {
    this.limpiarMEssages();
    this.isLoading = true;

    let params = `ent=${this.entcod}&eje=${this.eje}&cgecod=${this.cge}`;

    this.http.get<any>(`${environment.backendUrl}/api/fac/transpaso-facturas?${params}`).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.page = 0;
        this.facturas = res;
        this.updatePagination();
      },
      error: (err) => {
        this.facturas = [];
        this.isLoading = false;
        this.facturaError = err.error.error ?? err.error;
      }
    })
  }
  private updatePagination(): void {
    const total = this.totalPages;
    if (total === 0) {
      this.page = 0;
      return;
    }
    if (this.page >= total) {
      this.page = total - 1;
    }
  }
  get paginatedFacturas(): any[] { if (!this.facturas || this.facturas.length === 0) return [];
    const start = this.page * this.pageSize; return this.facturas.slice(start, start + this.pageSize);
  }
  get totalPages(): number { return Math.max(1, Math.ceil((this.facturas?.length ?? 0) / this.pageSize)); }
  prevPage(): void { if (this.page > 0) this.page--; }
  nextPage(): void { if (this.page < this.totalPages - 1) this.page++; }
  goToPage(event: any): void {const inputPage = Number(event.target.value);
    if (inputPage >= 1 && inputPage <= this.totalPages) { this.page = inputPage - 1; }
  }

  facturaSearch: string = '';
  fechasType: 'registro' | 'factura' = 'factura';
  desde: string = '';
  hasta: string = '';
  search() {
    this.limpiarMEssages();

    let params = `ent=${this.entcod}&eje=${this.eje}&cgecod=${this.cge}`;

    if (this.facturaSearch && this.facturaSearch.trim() !== '') {
      params += `&main_search=${encodeURIComponent(this.facturaSearch)}`;
    }
    params += `&fechaType=${this.fechasType}`;
    if (this.desde && this.desde.trim() !== '') {
      params += `&desde=${this.desde}T00:00:00`;
    }
    if (this.hasta && this.hasta.trim() !== '') {
      params += `&hasta=${this.hasta}T23:59:59`;
    }

    this.isLoading = true;
    this.http.get<any>(`${environment.backendUrl}/api/fac/transpaso-facturas?${params}`).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.page = 0;
        this.facturas = res;
        this.updatePagination();
      },
      error: (err) => {
        this.isLoading = false;
        this.facturaError = err.error.error ?? err.error;
        this.facturas = [];
      }
    });
  }

  limpiarSearch() {
    this.facturaSearch = '';
    this.fechasType = 'factura';
    this.desde = '';
    this.hasta = '';
    this.facturas = [];
    this.fetchFacturas();
  }

  sortField: 'facnum' | 'tercod' | 'ternom' | 'ternif' | 'facfre' | 'facimp' | 'facdto' | 'facdoc' | 'facann' | 'facfac' | 'facdat' | 'factxt' | 'facado' |'FFACFCO' | null = null;
  sortColumn: string = '';
  sortDirection: 'asc' | 'desc' = 'asc';
  private defaultProveedores: any[] = [];
  toggleSort(column: string) {
    if (this.sortColumn === column) {
      this.sortDirection = this.sortDirection === 'asc' ? 'desc' : 'asc';
    } else {
      this.sortColumn = column;
      this.sortDirection = 'asc';
    }
    this.applySort();
    this.page = 0;
    this.updatePagination();
  }

  private applySort(): void {
    if (!this.sortColumn) return;
    this.facturas.sort((a, b) => {
      let aValue: any;
      let bValue: any;
      aValue = a[this.sortColumn];
      bValue = b[this.sortColumn];

      const aNum = Number(aValue);
      const bNum = Number(bValue);
      if (!isNaN(aNum) && !isNaN(bNum)) {
        return this.sortDirection === 'asc' ? aNum - bNum : bNum - aNum;
      }

      aValue = (aValue ?? '').toString().toUpperCase();
      bValue = (bValue ?? '').toString().toUpperCase();
      if (aValue < bValue) return this.sortDirection === 'asc' ? -1 : 1;
      if (aValue > bValue) return this.sortDirection === 'asc' ? 1 : -1;
      return 0;
    });
  }

  private startX: number = 0;
  private startWidth: number = 0;
  private resizingColIndex: number | null = null;
  startResize(event: MouseEvent, colIndex: number) {
    this.resizingColIndex = colIndex;
    this.startX = event.pageX;
    const th = (event.target as HTMLElement).parentElement as HTMLElement;
    this.startWidth = th.offsetWidth;

    document.addEventListener('mousemove', this.onResizeMove);
    document.addEventListener('mouseup', this.stopResize);
  }

  onResizeMove = (event: MouseEvent) => {
    if (this.resizingColIndex === null) return;
    const table = document.querySelector('.main-table') as HTMLTableElement;
    if (!table) return;
    const th = table.querySelectorAll('th')[this.resizingColIndex] as HTMLElement;
    if (!th) return;
    const diff = event.pageX - this.startX;
    th.style.width = (this.startWidth + diff) + 'px';
  };

  stopResize = () => {
    document.removeEventListener('mousemove', this.onResizeMove);
    document.removeEventListener('mouseup', this.stopResize);
    this.resizingColIndex = null;
  };

  formatDate = (v: any) => {
    if (!v && v !== 0) return '';
    const s = String(v);
    const isoDate = s.match(/^(\d{4})-(\d{2})-(\d{2})/);
    if (isoDate) return `${isoDate[3]}/${isoDate[2]}/${isoDate[1]}`;

    const d = new Date(s);
    return isNaN(d.getTime()) ? s : d.toLocaleDateString('es-ES');
  };

  formatCurrency = (value: any) => {
    if (value === null || value === undefined || value === '') return '';
    return new Intl.NumberFormat('es-ES', {
      style: 'currency',
      currency: 'EUR',
      minimumFractionDigits: 2
    }).format(Number(value));
  };

  private parseMoney(value: any): number {
    if (value === null || value === undefined || value === '') return 0;
    if (typeof value === 'number') return value;

    let stringValue = String(value).trim();
    const isParenthesizedNegative = /^\(.*\)$/.test(stringValue);

    if (isParenthesizedNegative) {
      stringValue = stringValue.replace(/[()]/g, '');
    }

    stringValue = stringValue
      .replace(/\u00A0/g, ' ')
      .replace(/[^\d.,-]/g, '');

    if (stringValue.includes(',')) {
      stringValue = stringValue.replace(/\./g, '').replace(',', '.');
    }

    const numberValue = parseFloat(stringValue);
    if (isNaN(numberValue)) return 0;

    return isParenthesizedNegative ? -numberValue : numberValue;
  }

  private applyExcelCurrencyFormat(
    worksheet: XLSX.WorkSheet,
    rowCount: number,
    currencyColumns: number[]
  ): void {
    const currencyFormat = '#,##0.00 [$€-es-ES]';

    for (let rowIndex = 2; rowIndex < rowCount + 2; rowIndex++) {
      for (const columnIndex of currencyColumns) {
        const cellAddress = XLSX.utils.encode_cell({
          r: rowIndex,
          c: columnIndex
        });

        const cell = worksheet[cellAddress];
        if (!cell) continue;

        cell.v = this.parseMoney(cell.v);
        cell.t = 'n';
        cell.z = currencyFormat;
      }
    }
  }

  DownloadPDF() {
    this.limpiarMEssages();

    const source = this.facturas;
    if (!source?.length) {
      this.facturaError = 'No hay datos para exportar.';
      return;
    }

    const rows = source.map((row: any) => ({
      facnum: row.facnum ?? '',
      tercod: row.tercod ?? '',
      ternom: row.ter.ternom ?? '',
      ternif: row.ter.ternif ?? '',
      facfre: this.formatDate(row.facfre),
      facimp: this.formatCurrency(row.facimp),
      facdto: row.facdto ?? '',
      facdoc: row.facdoc ?? '',
      facann: row.facann ?? '',
      facfac: row.facfac ?? '',
      facdat: this.formatDate(row.facdat),
      fctxt: row.factxt ?? '',
      facado: row.facado ?? '',
      facfco: this.formatDate(row.facfco)
    }));

    const columns = [
      { header: 'Número Registro', dataKey: 'facnum' },
      { header: 'Código Prov', dataKey: 'tercod' },
      { header: 'Nombre Proveedor', dataKey: 'ternom' },
      { header: 'NIF Prov', dataKey: 'ternif' },
      { header: 'F.Registro', dataKey: 'facfre' },
      { header: 'Importe', dataKey: 'facimp' },
      { header: 'Descuentos', dataKey: 'facdto'},
      { header: 'Núm. Factura', dataKey: 'facdoc' },
      { header: 'Año', dataKey: 'facann' },
      { header: 'R.C.F', dataKey: 'facfac' },
      { header: 'F.Factura', dataKey: 'facdat' },
      { header: 'Descripción', dataKey: 'factxt'},
      { header: 'OP.Contable', dataKey: 'facado' },
      { header: 'F.Contable', dataKey: 'facfco' }
    ];

    const doc = new jsPDF({ orientation: 'landscape', unit: 'mm', format: 'a4' });
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(12);

    autoTable(doc, {
      startY: 20,
      columns,
      body: rows.map(row => columns.map(c => row[c.dataKey as keyof typeof row] ?? '')),
      styles: { font: 'helvetica', fontSize: 8 },
      tableWidth: 'wrap',
      headStyles: {
        fillColor: [240, 240, 240],
        textColor: [33, 53, 71],
        fontStyle: 'bold',
        halign: 'left'
      },
      didParseCell: (data) => {
        if (data.section === 'body' && [0, 1, 5, 13].includes(data.column.index)) {
          data.cell.styles.halign = 'right';
        }
        if (data.section === 'body' && data.column.index === 5) {
          data.cell.styles.overflow = 'ellipsize';
          data.cell.styles.fontSize = 7;
        }
      },
      columnStyles: {
        facnum: { cellWidth: 15, halign: 'right' },
        tercod: { cellWidth: 15 },
        ternom: { cellWidth: 36 },
        ternif: { cellWidth: 20 },
        facfre: { cellWidth: 20 },
        facimp: { cellWidth: 15 },
        facdto: { cellWidth: 15 },
        facdoc: { cellWidth: 20 },
        facann: { cellWidth: 15 },
        facfac: { cellWidth: 18 },
        facdat: { cellWidth: 20 },
        factxt: { cellWidth: 35 },
        facado: { cellWidth: 15 },
        facfco: { cellWidth: 20 }
      },
      didDrawPage: () => {
        doc.setFontSize(10);
        doc.text('Listado de transapo de facturas', 14, 10);
      }
    });

    doc.save('transapo_facturas.pdf');
  }

  downloadExcel() {
    this.limpiarMEssages();
    const rows = this.facturas;
    if (!rows || rows.length === 0) {
      this.facturaError = 'No hay datos para exportar.';
      return;
    }

    const exportRows = rows.map(row => ({
      facnum: row.facnum ?? '',
      tercod: row.tercod ?? '',
      ternom: row.ter.ternom ?? '',
      ternif: row.ter.ternif ?? '',
      facfre: this.formatDate(row.facfre) ?? '',
      facimp: row.facimp ?? '',
      facdto: row.facdto ?? '',
      facdoc: row.facdoc ?? '',
      facann: row.facann ?? '',
      facfac: row.facfac ?? '',
      facdat: this.formatDate(row.facdat) ?? '',
      factxt: row.factxt ?? '',
      facado: row.facado ?? '',
      facfco: this.formatDate(row.facfco) ?? ''
    }));
  
    const worksheet = XLSX.utils.aoa_to_sheet([]);
    XLSX.utils.sheet_add_aoa(worksheet, [['Listado de transpaso de facturas']], { origin: 'A1' });
    worksheet['!merges'] = [{ s: { r: 0, c: 0 }, e: { r: 0, c: 3 } }];
    XLSX.utils.sheet_add_aoa(worksheet, [['N.Registro', 'Código Prov', 'Nombre Proveedor', 'NIF', 'F.Registro', 'Importe', 'Descuentos', 'Núm. Factura', 'Año', 'R.C.F', 'F.Factura', 'Descripción', 'OP.Contable', 'F.Contable']], { origin: 'A2' });
    XLSX.utils.sheet_add_json(worksheet, exportRows, { origin: 'A3', skipHeader: true });

    worksheet['!cols'] = [
      { wch: 10 },
      { wch: 12 },
      { wch: 40 },
      { wch: 15 },
      { wch: 15 },
      { wch: 10 },
      { wch: 10 },
      { wch: 20 },
      { wch: 10 },
      { wch: 10 },
      { wch: 15 },
      { wch: 40 },
      { wch: 15 },
      { wch: 15 }
    ];
  
    this.applyExcelCurrencyFormat(worksheet, exportRows.length, [5]);
    const workbook = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(workbook, worksheet, 'Facturas');
    const buffer = XLSX.write(workbook, { bookType: 'xlsx', type: 'array' });
    saveAs(
      new Blob([buffer], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }),
      'transapo_facturas.xlsx'
    );
  }

  //misc
  limpiarMEssages() {
    this.facturaSuccess = '';
    this.facturaError = '';
  }
}