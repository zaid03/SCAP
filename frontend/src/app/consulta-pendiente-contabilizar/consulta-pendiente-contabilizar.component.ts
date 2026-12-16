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
  selector: 'app-consulta-pendiente-contabilizar',
  imports: [ CommonModule ,FormsModule, SidebarComponent],
  providers: [DatePipe],
  templateUrl: './consulta-pendiente-contabilizar.component.html',
  styleUrls: ['./consulta-pendiente-contabilizar.component.css']
})

export class ConsultaPendienteContabilizarComponent {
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

  //global variables
  private entcod: number | null = null;
  private eje: number | null = null;
  facturas: any[] = [];
  private backupFacturas: any[] = [];
  page = 0;
  pageSize = 20;
  public Math = Math;

  constructor(private http: HttpClient, private router: Router, private datePipe: DatePipe ) {}

  isLoading: boolean = false;
  facturaSuccess: string = '';
  facturaError: string = '';
  ngOnInit(): void{
    this.limpiarMEssages();
    const entidad = sessionStorage.getItem('Entidad');
    const eje = sessionStorage.getItem('EJERCICIO'); 

    if (entidad) {const parsed = JSON.parse(entidad); this.entcod = parsed.ENTCOD;}
    if (eje) {const parsed = JSON.parse(eje); this.eje = parsed.eje;}

    if (!entidad || this.entcod === null || !eje || this.eje === null) {
      sessionStorage.clear();
      alert('Debes iniciar sesión para acceder a esta página.');
      this.router.navigate(['/login']);
      return;
    }

    this.fetchFacturas();
  }

  fetchFacturas() {
    this.isLoading = true;
    this.limpiarMEssages();

    this.http.get<any>(`${environment.backendUrl}/api/fde/fetch-pendiente-del-contabilizar/${this.entcod}/${this.eje}`).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.facturas = res;
        this.backupFacturas = [...this.facturas];
        this.updatePagination;
      },
      error: (err) => {
        this.facturas = [];
        this.facturaError = err.error.error || err.error;
        this.isLoading = false;
      }
    })
  }

  proveedor: string = '';
  centroGestor: string = '';
  economica: string = '';
  ano: number | null = null;
  search() {
    this.isLoading = true;
    this.limpiarMEssages();

    let params = new HttpParams().set('ent', this.entcod || '').set('eje', this.eje || '');
    if (this.proveedor) params = params.set('proveedor', this.proveedor);
    if (this.centroGestor) params = params.set('centroGestor', this.centroGestor);
    if (this.economica) params = params.set('economica', this.economica);
    if (this.ano !== null) params = params.set('ano', this.ano);

    this.http.get<any>(`${environment.backendUrl}/api/fde/search-pendiente-contabilizar`, { params }).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.facturas = res;
        this.updatePagination();
      },
      error: (err) => {
        this.facturas = [];
        this.isLoading = false;
        this.facturaError = err.error.error || err.error;
      }
    })
  }

  limpiarSearch() {
    this.proveedor = '';
    this.centroGestor = '';
    this.economica = '';
    this.ano = null;
    this.fetchFacturas();
  }

  private updatePagination(): void {const total = this.totalPages;
    if (total === 0) {this.page = 0; return;}
    if (this.page >= total) {this.page = total - 1;}
  }
  get paginatedFacturas(): any[] {if (!this.facturas || this.facturas.length === 0) return []; const start = this.page * this.pageSize; return this.facturas.slice(start, start + this.pageSize);}
  get totalPages(): number {return Math.max(1, Math.ceil((this.facturas?.length ?? 0) / this.pageSize));}
  prevPage(): void {if (this.page > 0) this.page--;}
  nextPage(): void {if (this.page < this.totalPages - 1) this.page++;}
  goToPage(event: any): void {const inputPage = Number(event.target.value); if (inputPage >= 1 && inputPage <= this.totalPages) {this.page = inputPage - 1;}}

  //main table functions
  sortField: 'facnum' | 'facann' | 'facfac' | 'facdoc' | 'facdat' | 'fdeorg' | 'fdefun' | 'fdeeco' | 'limporte' | 'ternif' | 'ternom' |'cgecod' | 'cgecod' | null = null;
  sortColumn: string = '';
  sortDirection: 'asc' | 'desc' = 'asc';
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

      if (this.sortColumn === 'limporte') {
        aValue = (a.fdeimp || 0) + (a.fdedif || 0);
        bValue = (b.fdeimp || 0) + (b.fdedif || 0);
      } else if (this.sortColumn === 'ternif') {
        aValue = a.fac?.ter?.ternif;
        bValue = b.fac?.ter?.ternif;
      } else if (this.sortColumn === 'ternom') {
        aValue = a.fac?.ter?.ternom;
        bValue = b.fac?.ter?.ternom;
      } else if (this.sortColumn === 'cgecod') {
        aValue = a.fac?.cgecod;
        bValue = b.fac?.cgecod;
      } else if (this.sortColumn === 'facann') {
        aValue = a.fac?.facann;
        bValue = b.fac?.facann;
      } else if (this.sortColumn === 'facfac') {
        aValue = a.fac?.facfac;
        bValue = b.fac?.facfac;
      } else if (this.sortColumn === 'facdat') {
        aValue = a.fac?.facdat;
        bValue = b.fac?.facdat;
      } else if (this.sortColumn === 'facdoc') {
        aValue = a.fac?.facdoc;
        bValue = b.fac?.facdoc;
      } else {
        aValue = a[this.sortColumn];
        bValue = b[this.sortColumn];
      }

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

  importe(fdeimp: number, fdedif: number) {
    if (!fdeimp && !fdedif) return 0;
    return this.parseMoney(fdeimp) + this.parseMoney(fdedif);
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

  private formatCurrency(value: any): string {
    if (value === null || value === undefined || value === '') return '';
    const numberValue = typeof value === 'number' ? value : Number(value);
    if (isNaN(numberValue)) return '';
    const formatted = new Intl.NumberFormat('es-ES', {
      style: 'currency',
      currency: 'EUR',
      minimumFractionDigits: 2
    }).format(numberValue);
    return formatted;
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
      facann: row.facann ?? '',
      facfac: row.facfac ?? '',
      facdoc: row.facdoc ?? '',
      facdat: this.formatDate(row.facdat) ?? '',
      fdeorg: row.fdeorg ?? '',
      fdefun: row.fdefun ?? '',
      fdeeco: row.fdeeco ?? '',
      importe: this.formatCurrency(this.importe(row.fdeimp, row.fdedif)),
      ternif: row.ternif,
      ternom: row.ternom,
      cgecod: row.cgecod
    }));

    const columns = [
      { header: 'Número', dataKey: 'facnum' },
      { header: 'Año Factura', dataKey: 'facann' },
      { header: 'Nº Registro C.F', dataKey: 'facfac' },
      { header: 'Referencia Fact', dataKey: 'facdoc' },
      { header: 'Fecha Factura', dataKey: 'facdat' },
      { header: 'Orgánica', dataKey: 'fdeorg' },
      { header: 'Programa', dataKey: 'fdefun' },
      { header: 'Económica', dataKey: 'fdeeco' },
      { header: 'Importe', dataKey: 'importe' },
      { header: 'NIF', dataKey: 'ternif' },
      { header: 'Nombre', dataKey: 'ternom' },
      { header: 'Centro Gestor', dataKey: 'cgecod' }
    ];

    const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' });
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(14);
    doc.text('Listado de facturas pendientes de contabilizar', 40, 40);

    autoTable(doc, {
      startY: 60,
      head: [columns.map(c => c.header)],
      body: rows.map(row => columns.map(c => row[c.dataKey as keyof typeof row] ?? '')),
      styles: { font: 'helvetica', fontSize: 8 },
      headStyles: { fillColor: [240, 240, 240], textColor: 33, fontStyle: 'bold' },
      didParseCell: (data) => {
        if (data.section === 'body' && (data.column.index === 8 || data.column.index === 0 || data.column.index === 2)) {
          data.cell.styles.halign = 'right';
        }
      },
      columnStyles: {
        facnum: { cellWidth: 10 },
        facann: { cellWidth: 10 },
        facfac: { cellWidth: 12 },
        facdoc: { cellWidth: 20 },
        facdat: { cellWidth: 20 },
        fdeorg: { cellWidth: 20 },
        fdefun: { cellWidth: 15 },
        fdeeco: { cellWidth: 15 },
        importe: { cellWidth: 15, halign: 'right' },
        ternif: { cellWidth: 15 },
        ternom: { cellWidth: 15 },
        cgecod: { cellWidth: 25 }
      }
    });
    doc.save('Consulta_del_pendiente_de_contabilizar.pdf');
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
      facann: row.facann ?? '',
      facfac: row.facfac ?? '',
      facdoc: row.facdoc ?? '',
      facdat: this.formatDate(row.facdat) ?? '',
      fdeorg: row.fdeorg ?? '',
      fdefun: row.fdefun ?? '',
      fdeeco: row.fdeeco ?? '',
      importe: this.formatCurrency(this.importe(row.fdeimp, row.fdedif)),
      ternif: row.ternif,
      ternom: row.ternom,
      cgecod: row.cgecod
    }));
  
    const worksheet = XLSX.utils.aoa_to_sheet([]);
    XLSX.utils.sheet_add_aoa(worksheet, [['Consulta del pendiente de contabilizar']], { origin: 'A1' });
    worksheet['!merges'] = [{ s: { r: 0, c: 0 }, e: { r: 0, c: 3 } }];
    XLSX.utils.sheet_add_aoa(worksheet, [[
      'Número',
      'Año Factura',
      'Nº Registro C.F',
      'Referencia Fact',
      'Fecha Factura',
      'Orgánica',
      'Programa',
      'Económica',
      'Importe',
      'NIF',
      'Nombre',
      'Centro Gestor'
    ]], { origin: 'A2' });
    XLSX.utils.sheet_add_json(worksheet, exportRows, { origin: 'A3', skipHeader: true });

    this.applyExcelCurrencyFormat(worksheet, exportRows.length, [8]);

    // Aligne à droite l'en-tête et les montants de la colonne Importe (I).
    for (let rowIndex = 1; rowIndex < exportRows.length + 2; rowIndex++) {
      const cell = worksheet[XLSX.utils.encode_cell({ r: rowIndex, c: 8 })];
      if (cell) {
        cell.s = { ...cell.s, alignment: { ...cell.s?.alignment, horizontal: 'right' } };
      }
    }

    worksheet['!cols'] = [
      { wch: 10 },
      { wch: 10 },
      { wch: 12 },
      { wch: 20 },
      { wch: 20 },
      { wch: 20 },
      { wch: 20 },
      { wch: 15 },
      { wch: 15 },
      { wch: 15 },
      { wch: 15 },
      { wch: 25 }
    ];
  
    const workbook = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(workbook, worksheet, 'Facturas');
    const buffer = XLSX.write(workbook, {
      bookType: 'xlsx',
      type: 'array',
      cellStyles: true
    });
    saveAs(
      new Blob([buffer], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }),
      'Consulta_del_pendiente_de_contabilizar.xlsx'
    );
  }

  formatDate = (v: any) => {
    if (!v && v !== 0) return '';
    const s = String(v);
    const d = new Date(s);
    return isNaN(d.getTime()) ? s : d.toLocaleDateString('es-ES');
  };

  //misc
  limpiarMEssages() {
    this.facturaSuccess = '';
    this.facturaError = '';
  }
}
