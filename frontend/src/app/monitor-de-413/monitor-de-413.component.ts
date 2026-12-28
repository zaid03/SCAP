import { Component, HostListener} from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { CommonModule, JsonPipe } from '@angular/common';
import { DatePipe } from '@angular/common';
import { SidebarComponent } from '../sidebar/sidebar.component';
import { CurrencyPipe } from '@angular/common';

import jsPDF from 'jspdf';
import autoTable from 'jspdf-autotable';
import { environment } from '../../environments/environment';
import * as XLSX from 'xlsx';
import { saveAs } from 'file-saver';

@Component({
  selector: 'app-monitor-de-413',
  standalone: true,
  imports: [CommonModule, FormsModule, SidebarComponent],
  providers: [DatePipe, CurrencyPipe],
  templateUrl: './monitor-de-413.component.html',
  styleUrls: ['./monitor-de-413.component.css']
})
export class MonitorDe413Component {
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

  constructor(private http: HttpClient, private router: Router, private datePipe: DatePipe, private currencyPipe: CurrencyPipe ) {}

  //global variables
  private entcod: number | null = null;
  eje: number | null = null;
  centroGestor: string = '';
  backupCge: string = '';
  private WSent: string = '';
  private WSorg: string = '';
  facturas: any[] = [];
  page = 0;
  totalPages: number = 0;
  pageSize = 20;
  mainFacturaSuccess: string = '';
  mainFacturaError: string = '';
  isLoading: boolean = false;
  isSearching: boolean = false;

  ngOnInit(): void{
    this.limpiarMEssages();
    const entidad = sessionStorage.getItem('Entidad');
    const eje = sessionStorage.getItem('EJERCICIO');
    const cge = sessionStorage.getItem('CENTROGESTOR');
    const entSession = sessionStorage.getItem('WSENT'); 
    const orgSession = sessionStorage.getItem('WSORG');  

    if (cge){ const parsed = JSON.parse(cge); this.centroGestor = parsed.value; this.backupCge = this.centroGestor}
    if (entidad) {const parsed = JSON.parse(entidad); this.entcod = parsed.ENTCOD;}
    if (eje) {const parsed = JSON.parse(eje); this.eje = parsed.eje;}
    if (entSession) {const parsed = JSON.parse(entSession); this.WSent = parsed.WSENT;}
    if (orgSession) {const parsed = JSON.parse(orgSession); this.WSorg = parsed.WSORG;}

    if (!entidad || this.entcod === null || !eje || this.eje === null) {
      sessionStorage.clear();
      alert('Debes iniciar sesión para acceder a esta página.');
      this.router.navigate(['/login']);
      return;
    }

    this.fetchFacturas();
    this.fetchItemsAmount();
  }

  //main table functions
  fetchFacturas() {
    let params = `ent=${this.entcod}&eje=${this.eje}&cge=${this.centroGestor}`;

    if (this.isSearching) {
      if (this.main_search) params += `&main_search=${encodeURIComponent(this.main_search)}`;
      if (this.fechaTipo) {
        if (this.fechaTipo) params += `&fechaTipo=${encodeURIComponent(this.fechaTipo)}`;
        if (this.fromDate) {
          params += `&fromDate=${this.fromDate}T00:00:00`;
        }
        if (this.toDate) {
          params += `&toDate=${this.toDate}T00:00:00}`;
        }
      }
    }
    if (this.sortColumn) {
      params += `&sort=${encodeURIComponent(this.sortColumn)}`;
      params += `&direction=${this.sortDirection}`;
    }
    params += `&page=${this.page}`;
    let url = `${environment.backendUrl}/api/fac/filter-413?${params}`;

    this.isLoading = true;
    this.http.get<any>(url).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.facturas = res;
      },
      error: (err) => {
        this.isLoading = false;
        this.facturas = [];
        this.mainFacturaError = err.error.error ?? err.error;
      }
    })
  }

  fetchItemsAmount() {
    let params = `ent=${this.entcod}&eje=${this.eje}&cge=${this.centroGestor}`;

    if (this.isSearching) {
      if (this.main_search) params += `&main_search=${encodeURIComponent(this.main_search)}`;
      if (this.fechaTipo) {
        if (this.fechaTipo) params += `&fechaTipo=${encodeURIComponent(this.fechaTipo)}`;
        if (this.fromDate) {
          params += `&fromDate=${this.fromDate}T00:00:00`;
        }
        if (this.toDate) {
          params += `&toDate=${this.toDate}T00:00:00}`;
        }
      }
    }

    this.http.get<any>(`${environment.backendUrl}/api/fac/count-413?${params}`).subscribe({
      next: (res) => {
        this.totalRowCount = Number(res);
        this.totalPages = Math.ceil(res / 20);
      },
      error: (err) => {
        console.warn(err.error.error || err.error);
      }
    })
  }
  prevPage(): void {
    if (this.page > 0) {
      this.page--;
      this.fetchFacturas();
    } 
  }
  nextPage(): void {
    if (this.page < this.totalPages - 1) {
      this.page++;
      this.fetchFacturas();
    }
  }
  goToPage(event: any): void {
    const requestedPage = Number(event.target.value) - 1;

    if (
      requestedPage >= 0 &&
      requestedPage < this.totalPages
    ) {
      this.page = requestedPage;
      this.fetchFacturas();
    }
  }

  main_search: string = '';
  fechaTipo: 'registro' | 'factura' | '' = '';
  fromDate: string = '';
  toDate: string = '';
  searchFactura() {
    this.selectedFacturasOp = [];
    const hasFilters = this.main_search.trim() !== '' || this.fechaTipo.trim() !== '' || this.fromDate.trim() !== '' || this.toDate.trim() !== '';

    this.isSearching = hasFilters;
    this.page = 0;
    this.sortColumn = '';
    this.fetchFacturas();
    this.fetchItemsAmount();
  }

  limpiarSearch() {
    this.limpiarMEssages();
    this.selectedFacturasOp = [];
    this.facturas = [];
    this.isSearching = false;
    this.main_search = '';
    this.fechaTipo = '';
    this.fromDate = '';
    this.toDate = '';
    this.centroGestor = this.backupCge;
    this.page = 0;
    this.fetchFacturas();
    this.fetchItemsAmount();
  }

  sortField: 'facnum' | 'tercod' | 'ter_TERNOM' | 'ter_TERNIF' | 'facfre' | 'facimp' | 'facdto' | 'facdoc' | 'facann' | 'facfac' | 'facdat' | 'concod' | 'factxt' | 'facado' | 'facfco' | null = null;
  sortColumn: string = '';
  sortDirection: 'asc' | 'desc' = 'asc';
  toggleSort(column: string): void {
    this.sortColumn =
      this.sortColumn === column
        ? this.sortColumn
        : column;

    this.sortDirection =
      this.sortColumn === column
        ? (this.sortDirection === 'asc' ? 'desc' : 'asc')
        : 'asc';

    this.page = 0;
    this.fetchFacturas();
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
    rowCount: number
  ): void {
    const currencyFormat = '#,##0.00 [$€-es-ES]';
    const currencyColumns = [5, 6];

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

  private buildPdfRows(rows: any[]): any[] {
    return rows.map(row => ({
      facnum: row.facnum ?? '',
      tercod: row.tercod ?? '',
      ternom: row.ter?.ternom ?? '',
      ternif: row.ter?.ternif ?? '',
      facfre: this.formatDate(row.facfre) ?? '',
      facimp: this.formatCurrency(row.facimp) ?? '',
      facdto: this.formatCurrency(row.facdto) ?? '',
      facdoc: row.facdoc ?? '',
      facann: row.facann ?? '',
      facfac: row.facfac ?? '',
      facdat: this.formatDate(row.facdat) ?? '',
      concod: row.concod ?? '',
      factxt: row.factxt ?? '',
      facado: row.facado ?? '',
      facfco: this.formatDate(row.facfco) ?? ''
    }));
  }

  fetchExportPage(page: number, pageSize: number): Promise<any[]> {
    let params = `ent=${this.entcod}&eje=${this.eje}&cge=${this.centroGestor}`;

    if (this.isSearching) {
      if (this.main_search) params += `&main_search=${encodeURIComponent(this.main_search)}`;
      if (this.fechaTipo) {
        if (this.fechaTipo) params += `&fechaTipo=${encodeURIComponent(this.fechaTipo)}`;
        if (this.fromDate) {
          params += `&fromDate=${this.fromDate}T00:00:00`;
        }
        if (this.toDate) {
          params += `&toDate=${this.toDate}T00:00:00}`;
        }
      }
    }
    if (this.sortColumn) {
      params += `&sort=${encodeURIComponent(this.sortColumn)}`;
      params += `&direction=${this.sortDirection}`;
    }
    params += `&page=${this.page}`;
    let url = `${environment.backendUrl}/api/fac/filter-413?${params}`;

    return new Promise((resolve, reject) => {
      this.http.get<any[]>(url).subscribe({
        next: resolve,
        error: reject
      });
    });
  }

  totalRowCount: number = 0;
  async downloadPdf(): Promise<void> {
    this.limpiarMEssages();
    if (!this.totalRowCount) {
      this.mainFacturaError = 'No hay datos para exportar.';
      return;
    }
    const doc = new jsPDF({
      orientation: 'landscape',
      unit: 'mm',
      format: 'a4'
    });
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(14);
    doc.text(
      'Monitor de la 413',
      doc.internal.pageSize.getWidth() / 2,
      12,
      { align: 'left' }
    );

    const columns = [
      { header: 'Número Registro', dataKey: 'facnum' },
      { header: 'Código Prov', dataKey: 'tercod' },
      { header: 'Nombre Proveedor', dataKey: 'ternom' },
      { header: 'NIF Prov', dataKey: 'ternif'},
      { header: 'F.Registro', dataKey: 'facfre' },
      { header: 'Importe', dataKey: 'facimp' },
      { header: 'Descuentos', dataKey: 'facdto' },
      { header: 'Núm. Factura', dataKey: 'facdoc' },
      { header: 'Año', dataKey: 'facann' },
      { header: 'R.C.F', dataKey: 'facfac' },
      { header: 'F.Factura', dataKey: 'facdat' },
      { header: 'Contrato AD', dataKey: 'concod' },
      { header: 'Descripción', dataKey: 'factxt' },
      { header: 'Op. Contable', dataKey: 'facado' },
      { header: 'F.contable', dataKey: 'facfco' },
    ];

    const exportPageSize = 2000;
    const totalExportPages = Math.ceil(this.totalRowCount / exportPageSize);

    for (let page = 0; page < totalExportPages; page++) {
      const rows = await this.fetchExportPage(page, exportPageSize);

      if (!rows.length) continue;

      const tableWidth = 270;
      const sideMargin = (doc.internal.pageSize.getWidth() - tableWidth) / 2;

      autoTable(doc, {
        startY: page === 0 ? 20 : undefined,
        columns,
        body: this.buildPdfRows(rows)
          .map(row =>
            columns.map(column =>
              row[column.dataKey as keyof typeof row] ?? ''
            )
          ),
        styles: { font: 'helvetica', fontSize: 8 },
        tableWidth,
        margin: { left: sideMargin, right: sideMargin },
        columnStyles: {
          0: { halign: 'right' }
        },
        headStyles: {
          fillColor: [240, 240, 240],
          textColor: [33, 53, 71],
          fontStyle: 'bold',
          halign: 'center'
        },
        didParseCell: (data) => {
        if (data.section === 'body' && [0, 5, 6].includes(data.column.index)) {
          data.cell.styles.halign = 'right';
        }
      },
        showHead: 'everyPage',
        didDrawPage: () => {
          doc.setFontSize(10);
        }
      });
    }

    doc.save('Monitor_de_413.pdf');
  }

  async downloadExcel(): Promise<void> {
    this.limpiarMEssages();

    if (!this.totalRowCount) {
      this.mainFacturaError = 'No hay datos para exportar.';
      return;
    }

    const exportPageSize = 2000;
    const totalExportPages = Math.ceil(
      this.totalRowCount / exportPageSize
    );

    const headers = [
      'Número Registro',
      'Código Prov',
      'Nombre Proveedor',
      'NIF Prov',
      'F.Registro',
      'Importe',
      'Descuentos',
      'Núm. Factura',
      'Año',
      'R.C.F',
      'F.Factura',
      'Contrato AD',
      'Descripción',
      'Op. Contable',
      'F.contable'
    ];

    const exportRows: any[][] = [];

    for (let page = 0; page < totalExportPages; page++) {
      const rows = await this.fetchExportPage(page, exportPageSize);

      for (const row of rows) {
        exportRows.push([
          row.facnum == null ? '' : Number(row.facnum),
          row.tercod == null ? '' : String(row.tercod),
          row.ter?.ternom ?? '',
          row.ter?.ternif ?? '',
          this.formatDate(row.facfre) ?? '',
          this.parseMoney(row.facimp) ?? '',
          this.parseMoney(row.facdto) ?? '',
          row.facdoc ?? '',
          row.facann == null ? '' : String(row.facann),
          row.facfac == null ? '' : String(row.facfac),
          this.formatDate(row.facdat) ?? '',
          row.concod == null ? '' : String(row.concod),
          row.factxt ?? '',
          row.facado ?? '',
          this.formatDate(row.facfco) ?? ''
        ]);
      }
    }

    if (!exportRows.length) {
      this.mainFacturaError = 'No hay datos para exportar.';
      return;
    }

    const worksheet = XLSX.utils.aoa_to_sheet([
      ['Listado de monitor de 413'],
      headers,
      ...exportRows
    ]);

    worksheet['!merges'] = [
      { s: { r: 0, c: 0 }, e: { r: 0, c: 3 } }
    ];

    this.applyExcelCurrencyFormat(worksheet, exportRows.length);
    worksheet['!cols'] = [
      { wch: 8 },
      { wch: 12 },
      { wch: 45 },
      { wch: 20 },
      { wch: 10 },
      { wch: 10 },
      { wch: 10 },
      { wch: 20 },
      { wch: 8 },
      { wch: 10 },
      { wch: 20 },
      { wch: 10 },
      { wch: 90 },
      { wch: 20 },
      { wch: 20 }
    ];

    const workbook = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(workbook, worksheet, 'Facturas');

    const buffer = XLSX.write(workbook, {
      bookType: 'xlsx',
      type: 'array',
      cellStyles: true
    });

    saveAs(
      new Blob([buffer], {
        type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
      }),
      'monitor_de_413.xlsx'
    );
  }

  //details grid
  selectedFacturas: any = null;
  showDetails(subfamilia: any) {
    this.limpiarMEssages();
    this.selectedFacturas = subfamilia;
    if (this.selectedFacturas.facfre) {
      this.selectedFacturas.facfre = this.datePipe.transform(this.selectedFacturas.facfre, 'yyyy-MM-dd');
    }

    this.openAlbarnaes();
  }

  closeDetails() {
    this.limpiarMEssages();
    this.selectedFacturas = null;
  }

  public getPendingApply(f: any): number {
    if (!f) return 0;
    const toNum = (v: any) => (v === null || v === undefined || v === '' ? 0 : Number(v) || 0);
    let pending = toNum(f.facimp) - (toNum(f.faciec) + toNum(f.facidi));
    return Math.round(pending * 100) / 100;
  }

  //sub detail grid's functions
  detailView: 'Albaranes' | 'Contabilización' = 'Albaranes';
  albaranesOptio: 'albaranes' | 'aplicaciones' | 'descuentos' = 'albaranes';
  albaranes: any[] = [];
  apalicaciones: any[] = [];
  descuentos: any[] = [];
  moreInfoMessageError: string = '';
  AlbaranesGrid: boolean = false;
  ContabilizacionGrid: boolean = false;
  albaranesGrid: boolean = false;
  aplicacionesGrid: boolean = false;
  descuentosGrid: boolean = false;
  openAlbarnaes() {
    this.limpiarMEssages();
    this.AlbaranesGrid = true;
    this.ContabilizacionGrid = false;
    this.detailView = 'Albaranes';
    this.setAlbaranesOptio('albaranes', this.selectedFacturas.facnum);
  }
  setAlbaranesOptio(option: 'albaranes' | 'aplicaciones' | 'descuentos', facnum: number): void {
    this.albaranesOptio = option;
    this.limpiarMEssages();
    this.albaranes = [];
    this.apalicaciones = [];
    this.descuentos = [];

    if ( option === 'albaranes') {this.fetchAlbaranesDEtail(facnum);}
    if ( option === 'aplicaciones') {this.fetchApplicacionesDetails(facnum);}
    if ( option === 'descuentos') {this.fetchDescuentosDetails(facnum);}
  }

  albaranError: string = '';
  albaranesDisabled: boolean = false;
  isLoadingDetails: boolean = false;
  isLoadingAlbaranes: boolean = false;
  fetchAlbaranesDEtail(facnum: number) {
    this.isLoadingDetails = true;
    this.isLoadingAlbaranes = true;
    this.albaranesDisabled = false;
    this.http.get<any>(`${environment.backendUrl}/api/alb/albaranes/${this.entcod}/${this.eje}/${facnum}`).subscribe({
      next: (response) => {
        this.albaranes = Array.isArray(response) ? response : [];
        this.isLoadingDetails = false;
        this.isLoadingAlbaranes = false;
        this.pageAlbaranes = 0;
      }, error: (err) => {
        this.albaranes = [];
        this.albaranesDisabled = false;
        this.albaranError = err.error.error ?? err.error;
        this.isLoadingDetails = false;
        this.isLoadingAlbaranes = false;
        this.pageAlbaranes = 0;
      }
    });
  }
  pageAlbaranes = 0;
  get paginatedAlbaranes(): any[] {if (!this.albaranes || this.albaranes.length === 0) return []; const start = this.pageAlbaranes * this.pageSize; return this.albaranes.slice(start, start + this.pageSize);}
  get totalPagesAlbaranes(): number {return Math.max(1, Math.ceil((this.albaranes?.length ?? 0) / this.pageSize));}
  prevPageAlbaranes(): void {if (this.pageAlbaranes > 0) this.pageAlbaranes--;}
  nextPageAlbaranes(): void {if (this.pageAlbaranes < this.totalPagesAlbaranes - 1) this.pageAlbaranes++;}
  goToPageAlbaranes(event: any): void { const inputPage = Number(event.target.value); 
    if (inputPage >= 1 && inputPage <= this.totalPagesAlbaranes) {this.pageAlbaranes = inputPage - 1;}
  }

  fetchApplicacionesDetails(facnum: number) {
    this.limpiarMEssages();
    this.isLoadingDetails = true;
    this.http.get<any>(`${environment.backendUrl}/api/fde/${this.entcod}/${this.eje}/${facnum}`).subscribe({
      next: (response) => {
        this.apalicaciones = response.map((item: any) => {
          if (item.FDEDIF !== undefined && item.FDEDIF !== null && item.FDEDIF !== '') {
            let value = String(item.FDEDIF)
              .replace(/[^\d,.-]/g, '')
              .replace(',', '.');
            const num = parseFloat(value);
            item.FDEDIF = isNaN(num) ? 0 : num;
          } else {
            item.FDEDIF = 0;
          }
          return item;
        });
        this.isLoadingDetails = false;
        this.pageAplicaiones = 0;
      },

      error: (err) => {
        this.apalicaciones = [];
        this.isLoadingDetails = false;
        this.pageAplicaiones = 0;
        this.moreInfoMessageError = err.error.error ?? err.error;
      }
    });
  }
  pageAplicaiones = 0;
  get paginatedApiciones(): any[] {if (!this.apalicaciones || this.apalicaciones.length === 0) return []; const start = this.pageAplicaiones * this.pageSize; return this.apalicaciones.slice(start, start + this.pageSize);}
  get totalPagesAplicaciones(): number {return Math.max(1, Math.ceil((this.apalicaciones?.length ?? 0) / this.pageSize));}
  prevPageAplicaiones(): void {if (this.pageAplicaiones > 0) this.pageAplicaiones--;}
  nextPageAplicaciones(): void {if (this.pageAplicaiones < this.totalPagesAplicaciones - 1) this.pageAplicaiones++;}
  goToPageAplicaciones(event: any): void { const inputPage = Number(event.target.value); 
    if (inputPage >= 1 && inputPage <= this.totalPagesAplicaciones) {this.pageAplicaiones = inputPage - 1;}
  }

  descuentosError: string = '';
  fetchDescuentosDetails(facnum: number) {
    this.isLoadingDetails = true;
    this.http.get<any>(`${environment.backendUrl}/api/fdt/${this.entcod}/${this.eje}/${facnum}`).subscribe({
      next: (response) => {
        this.descuentos = response;
        this.isLoadingDetails = false;
        this.pageDescuentos = 0;
      }, error: (err) => {
        this.descuentos = [];
        this.descuentosError = err.error.error ?? err.error;
        this.isLoadingDetails = false;
        this.pageDescuentos = 0;
      }
    });
  }
  pageDescuentos = 0;
  get paginatedDescuentos(): any[] {if (!this.descuentos || this.descuentos.length === 0) return []; const start = this.pageDescuentos * this.pageSize; return this.descuentos.slice(start, start + this.pageSize);}
  get totalPagesDescuentos(): number {return Math.max(1, Math.ceil((this.descuentos?.length ?? 0) / this.pageSize));}
  prevPageDescuentos(): void {if (this.pageDescuentos > 0) this.pageDescuentos--;}
  nextPageDescuentos(): void {if (this.pageDescuentos < this.totalPagesDescuentos - 1) this.pageDescuentos++;}
  goToPageDescuentos(event: any): void { const inputPage = Number(event.target.value); 
    if (inputPage >= 1 && inputPage <= this.totalPagesDescuentos) {this.pageDescuentos = inputPage - 1;}
  }

  formatPrice(value: number | null): string {
    return this.currencyPipe.transform(
      value ?? 0,
      'EUR',
      'symbol',
      '1.2-2',
      'es-ES'
    ) ?? '';
  }

  //fetching op contable
  selectedFacturasOp: any[] = [];
  selectFacturas(factura: any) {
    if (this.selectedFacturasOp.includes(factura)) {
      const index = this.selectedFacturasOp.indexOf(factura);
      if(index !== -1) {
        this.selectedFacturasOp.splice(index, 1);
      }
    } else {
      this.selectedFacturasOp = [...this.selectedFacturasOp, factura];
    }
  }

  isFacturaSelected(a: any): boolean {
    return this.selectedFacturasOp.includes(a);
  }

  buscarOpGrid: boolean = false;
  openBuscarOp() {
    this.limpiarMEssages();
    if (this.selectedFacturasOp.length === 0) {
      this.mainFacturaError = 'Debes seleccionar al menos una factura.';
      return;
    } else {
      this.buscarOpGrid = true;
    }
  }

  closeBuscarOp() {
    this.limpiarMEssages();
    this.buscarOpGrid = false;
  }

  isBuscar: boolean = false;
  OpContableErrores: Array<{ type: 'success' | 'error'; message: string }> = [];

  private getOperationErrorMessage(error: any): string {
    const body = error?.error;
    if (typeof body === 'string') return body;
    if (body && typeof body === 'object') {
      const message = body.message ?? body.error;
      if (message) return String(message);
      return JSON.stringify(body) ?? String(body);
    }
    return error?.message ?? String(error);
  }

  launchOp() {
    const selectedFacturas = this.selectedFacturasOp;
    this.OpContableErrores = [];
    this.buscarOpGrid = false;

    this.isBuscar = true;
    let pendingRequests = selectedFacturas.length;
    const finishRequest = () => {
      pendingRequests--;
      if (pendingRequests === 0) this.isBuscar = false;
    };

    selectedFacturas.forEach((element: any) => {
      const factdc = element.factdc;
      const facann = element.facann;
      const facfac = element.facfac;
      const payload: any = {
        "org": this.WSorg,
        "ent": this.WSent,
        "eje": this.eje,
        "usu": environment.sicalUsername,
        "pwd": environment.sicalPassword,
        "publicKey": environment.sicalPublicKey,
        "tipoRegistro": factdc,
        "annoRegistro": facann,
        "numRegistro": facfac
      }

      this.http.post<any[]>(`${environment.backendUrl}/api/facturas/consulta`, payload).subscribe({
        next: (res) => {
          const facturaConsultada = res?.[0];
          const numOpeDefinitiva = facturaConsultada?.numOpeDefinitiva;
          if (numOpeDefinitiva == null || numOpeDefinitiva === '') {
            this.OpContableErrores.push({
              type: 'error',
              message: `factura : ${element.facnum} : error: Factura no esta contabilizada`
            });
            finishRequest();
            return;
          }

          const rawDate = String(facturaConsultada?.fecAprobacion ?? '').trim();
          if (rawDate) {
            const isoDate = /^\d{8}$/.test(rawDate) ? `${rawDate.slice(0, 4)}-${rawDate.slice(4, 6)}-${rawDate.slice(6, 8)}` : /^(\d{2})\/(\d{2})\/(\d{4})$/.test(rawDate) ? `${rawDate.slice(6, 10)}-${rawDate.slice(3, 5)}-${rawDate.slice(0, 2)}` : rawDate;
            const facfco = /^\d{4}-\d{2}-\d{2}$/.test(isoDate) ? `${isoDate}T00:00:00` : isoDate || null;

            const payloadFactura = {
              "ENT": this.entcod,
              "EJE": this.eje,
              "FACNUM": element.facnum,
              "FACADO": numOpeDefinitiva,
              "FACFCO": facfco
            }
            this.http.patch(`${environment.backendUrl}/api/fac/contable-413`, payloadFactura).subscribe({
              next: () => {
                this.OpContableErrores.push({
                  type: 'success',
                  message: `factura: ${element.facnum}, Message: Op contable cambiado con exíto`
                });
                finishRequest();
              },
              error: (err) => {
                this.OpContableErrores.push({
                  type: 'error',
                  message: `factura: ${element.facnum}, error: ${this.getOperationErrorMessage(err)}`
                });
                finishRequest();
              }
            });
            return;
          }

          this.OpContableErrores.push({
            type: 'error',
            message: `factura : ${element.facnum} : error: Fecha de aprobación sin resultado`
          });
          finishRequest();
        },error: (err) => {
          this.OpContableErrores.push({
            type: 'error',
            message: `factura : ${element.facnum} : error: ${this.getOperationErrorMessage(err)}`
          });
          finishRequest();
        }
      });
    });
  }

  closeMessages() {
    this.limpiarMEssages();
    this.OpContableErrores = [];
    this.selectedFacturasOp = [];
  }

  //misc 
  limpiarMEssages() {
    this.mainFacturaSuccess = '';
    this.mainFacturaError = '';
    this.descuentosError = '';
    this.moreInfoMessageError = '';
    this.albaranError = '';
    this.OpContableErrores = [];
  }
}