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
  selector: 'app-gestion-facturas-contabilizadas',
  standalone: true,
  imports: [ CommonModule ,FormsModule, SidebarComponent],
  providers: [DatePipe, CurrencyPipe],
  templateUrl: './gestion-facturas-contabilizadas.component.html',
  styleUrls: ['./gestion-facturas-contabilizadas.component.css']
})
export class GestionFacturasContabilizadasComponent {
  constructor(private http: HttpClient, private router: Router, private datePipe: DatePipe, private currencyPipe: CurrencyPipe ) {}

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
  centroGestor: string = '';
  backupCge: string = '';
  private WSent: string = '';
  private WSorg: string = '';
  public estadogc: number | null = null;
  isBtnDsbld: boolean = false;
  facturas: any[] = [];
  page = 0;
  pageSize = 20;
  estadoMessage: string = '';

  ngOnInit(): void{
    this.limpiarMEssages();
    const entidad = sessionStorage.getItem('Entidad');
    const eje = sessionStorage.getItem('EJERCICIO');
    const cge = sessionStorage.getItem('CENTROGESTOR');
    const estadoCentroGestor = sessionStorage.getItem('ESTADOGC');
    const entSession = sessionStorage.getItem('WSENT'); 
    const orgSession = sessionStorage.getItem('WSORG');   

    if (cge){ const parsed = JSON.parse(cge); this.centroGestor = parsed.value; this.backupCge = this.centroGestor;}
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

    if(estadoCentroGestor){
      const parsed = JSON.parse(estadoCentroGestor);
      this.estadogc = parsed.value;

      if (this.estadogc === 1) {
        this.estadoMessage = 'Centro Gestor CERRADO';
        this.isBtnDsbld = true;
      }
      if ( this.estadogc === 2) {
        this.estadoMessage = 'Centro Gestor CERRADO para CONTABILIZAR';
        this.isBtnDsbld = true;
      }
    }

    this.fetchFacturas();
  }

  isLoading: boolean = false;
  facturaSuccesss: string = '';
  facturaError: string = '';
  fromDate: string = '';
  toDate: string = '';
  fechaTipo: 'registro' | 'factura' | 'contable' | 'Fecha' | '' = '';
  estadoTipo: 'contabilizadas' = 'contabilizadas';
  facturaSearch: string = '';
  searchQuery: string = '';
  isSearching: boolean = false;
  fetchFacturas() {
    if ((this.fromDate || this.toDate) && !this.fechaTipo) {
      this.facturaError = 'Seleccione un tipo de fecha antes de buscar.';
      return;
    }

    const params: Record<string, string> = {
      ent: String(this.entcod),
      eje: String(this.eje),
      cgecod: this.centroGestor,
      estado:  this.estadoTipo
    };

    if (this.isSearching) {
      if (this.fechaTipo) {params['fecha'] = this.fechaTipo;}
      if (this.fromDate && this.fromDate.trim() !== '') {params['fromDate'] = this.fromDate;}
      if (this.toDate && this.toDate.trim() !== '') {params['toDate'] = this.toDate;}
      if (this.facturaSearch && this.facturaSearch.trim() !== '') {params['ej_factura'] = this.facturaSearch;}
      if (this.searchQuery && this.searchQuery.trim() !== '') {params['main_filter'] = this.searchQuery;}
    }

    this.isLoading = true;
    this.http.get<any[]>(`${environment.backendUrl}/api/fac/search-factura`, {params} )
    .subscribe({
      next: (res) => {
        this.facturas = res;
        this.page = 0;
        // this.updatePagination();
        this.isLoading = false;
      },
      error: (err) => {
        this.facturas = [];
        this.facturaError = err.error.error ?? err.error;
        this.isLoading = false;
      }
    });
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
  get paginatedFacturas(): any[] {
    if (!this.facturas || this.facturas.length === 0) return [];
    const start = this.page * this.pageSize;
    return this.facturas.slice(start, start + this.pageSize);
  }
  get totalPages(): number {
    return Math.max(1, Math.ceil((this.facturas?.length ?? 0) / this.pageSize));
  }
  prevPage(): void {
    if (this.page > 0) this.page--;
  }
  nextPage(): void {
    if (this.page < this.totalPages - 1) this.page++;
  }
  goToPage(event: any): void {
    const inputPage = Number(event.target.value);
    if (inputPage >= 1 && inputPage <= this.totalPages) {
      this.page = inputPage - 1;
    }
  }
  
  searchFacturas() {
    this.limpiarMEssages();
    this.isSearching = true;
    this.page = 0;
    this.sortField = null;
    this.sortDirection = 'asc';
    this.fetchFacturas();
  }

  limpiarSearch() {
    this.limpiarMEssages();
    this.fromDate = '';
    this.toDate = '';
    this.fechaTipo = '';
    this.estadoTipo = 'contabilizadas';
    this.facturaSearch = '';
    this.searchQuery = '';
    this.isSearching = false;
    this.fetchFacturas();
  }

  onEjeInput(event: Event) {
    const input = event.target as HTMLInputElement;
    const sanitized = input.value.replace(/\D+/g, '').slice(0, 4);
    input.value = sanitized;
    this.facturaSearch = sanitized;
  }


  //main table functions
  sortField: 'facnum' | 'tercod' | 'ter_TERNOM' | 'ter_TERNIF' | 'facfre' | 'facimp' | 'facdoc' | 'facann' | 'facfac' | 'facdat' | 'concod' | 'facado' | 'facfco' |'getPendingApply(p)' | 'cgecod' | 'getStaus(p.facado, p.facimp, p.faciec, p.facidi)' | null = null;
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

      if (this.sortColumn === 'getPendingApply(p)') {
        aValue = this.getPendingApply(a);
        bValue = this.getPendingApply(b);
      } else if (this.sortColumn === 'getStaus(p.facado, p.facimp, p.faciec, p.facidi)') {
        aValue = this.getStaus(a.facado, a.facimp, a.faciec, a.facidi);
        bValue = this.getStaus(b.facado, b.facimp, b.faciec, b.facidi);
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

  public getPendingApply(f: any): number {
    if (!f) return 0;
    const toNum = (v: any) => (v === null || v === undefined || v === '' ? 0 : Number(v) || 0);
    let pending = toNum(f.facimp) - (toNum(f.faciec) + toNum(f.facidi));
    return Math.round(pending * 100) / 100;
  }

  public getStaus(facado: any, facimp: any, faciec: any, facidi:any ){
    if (facado !== null && facado !== undefined && facado !== '') {
      return 'contabilizada';
    }

    const FACIEC = Number(faciec);
    const FACIMP = Number(facimp);
    const FACIDI = Number(facidi);
    const imp = Math.round(FACIMP * 100) / 100;
    const applied = Math.round((FACIEC + FACIDI) * 100) / 100;

    if ((facado === null || facado === undefined || facado === '') && imp === applied) {
      return 'Pte. Aplicada';
    }

    return 'Pte. Sin aplicar';
  }

  formatDate = (v: any) => {
    if (!v && v !== 0) return '';
    const s = String(v);
    const isoDate = s.match(/^(\d{4})-(\d{2})-(\d{2})/);
    if (isoDate) return `${isoDate[3]}/${isoDate[2]}/${isoDate[1]}`;

    const d = new Date(s);
    return isNaN(d.getTime()) ? s : d.toLocaleDateString('es-ES');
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

  formatCurrency = (value: any) => {
    if (value === null || value === undefined || value === '') return '';
    return new Intl.NumberFormat('es-ES', {
      style: 'currency',
      currency: 'EUR',
      minimumFractionDigits: 2
    }).format(Number(value));
  };

  private applyExcelCurrencyFormat(
    worksheet: XLSX.WorkSheet,
    rowCount: number
  ): void {
    const currencyFormat = '#,##0.00 [$€-es-ES]';
    const currencyColumns = [5, 13];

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

    const rows = source.map((row: any, index: number) => ({
      facnum: row.facnum ?? '',
      tercod: row.tercod ?? '',
      ternom: row.ter_TERNOM ?? '',
      ternif: row.ter_TERNIF ?? '',
      facfre: this.formatDate(row.facfre),
      facimp: this.formatCurrency(row.facimp),
      facdoc: row.facdoc ?? '',
      facann: row.facann ?? '',
      facfac: row.facfac ?? '',
      facdat: this.formatDate(row.facdat),
      concod: row.concod ?? '',
      facado: row.facado ?? '',
      facfco: this.formatDate(row.facfco),
      pendingApply: this.formatCurrency(this.getPendingApply(row)),
      cgecod: row.cgecod ?? '',
      estado: this.getStaus(row.facado, row.facimp, row.faciec, row.facidi)
    }));

    const columns = [
      { header: 'Número Registro', dataKey: 'facnum' },
      { header: 'Código Prov', dataKey: 'tercod' },
      { header: 'Nombre Proveedor', dataKey: 'ternom' },
      { header: 'NIF Prov', dataKey: 'ternif' },
      { header: 'F.Registro', dataKey: 'facfre' },
      { header: 'Importe total', dataKey: 'facimp' },
      { header: 'Núm. Factura', dataKey: 'facdoc' },
      { header: 'Año', dataKey: 'facann' },
      { header: 'R.C.F', dataKey: 'facfac' },
      { header: 'F.Factura', dataKey: 'facdat' },
      { header: 'Contrato AD', dataKey: 'concod' },
      { header: 'Op. Contable', dataKey: 'facado' },
      { header: 'F. Contable', dataKey: 'facfco' },
      { header: 'Pte. Aplicar', dataKey: 'pendingApply' },
      { header: 'C. Gestor', dataKey: 'cgecod' },
      { header: 'Estado', dataKey: 'estado' }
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
        if (data.section === 'body' && [5, 13].includes(data.column.index)) {
          data.cell.styles.overflow = 'ellipsize';
          data.cell.styles.fontSize = 7;
        }
      },
      columnStyles: {
        facnum: { cellWidth: 15, halign: 'right' },
        tercod: { cellWidth: 15 },
        ternom: { cellWidth: 28 },
        ternif: { cellWidth: 18 },
        facfre: { cellWidth: 18 },
        facimp: { cellWidth: 17, overflow: 'ellipsize' },
        facdoc: { cellWidth: 20 },
        facann: { cellWidth: 15 },
        facfac: { cellWidth: 15 },
        facdat: { cellWidth: 20 },
        concod: { cellWidth: 15 },
        facado: { cellWidth: 15 },
        facfco: { cellWidth: 15 },
        pendingApply: { cellWidth: 17, overflow: 'ellipsize' },
        cgecod: { cellWidth: 14 },
        estado: { cellWidth: 20 }
      },
      didDrawPage: (dataArg) => {
        doc.setFontSize(10);
        doc.text('Lista de facturas contabilizadas', 14, 10);
      }
    });

    doc.save('facturas_contabilizadas.pdf');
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
      ternom: row.ter_TERNOM ?? '',
      ternif: row.ter_TERNIF ?? '',
      facfre: this.formatDate(row.facfre) ?? '',
      facimp: this.parseMoney(row.facimp),
      facdoc: row.facdoc ?? '',
      facann: row.facann ?? '',
      facfac: row.facfac ?? '',
      facdat: this.formatDate(row.facdat) ?? '',
      concod: row.concod ?? '',
      facado: row.facado ?? '',
      facfco: this.formatDate(row.facfco) ?? '',
      getPendingApply: this.parseMoney(this.getPendingApply(row)),
      cgecod: row.cgecod ?? '',
      getStaus: this.getStaus(row.facado, row.facimp, row.faciec, row.facidi) ?? ''
    }));
  
    const worksheet = XLSX.utils.aoa_to_sheet([]);
    XLSX.utils.sheet_add_aoa(worksheet, [['Listado de facturas contabilizadas']], { origin: 'A1' });
    worksheet['!merges'] = [{ s: { r: 0, c: 0 }, e: { r: 0, c: 3 } }];
    XLSX.utils.sheet_add_aoa(worksheet, [[
      'N.Registro',
      'Código Prov',
      'Nombre Proveedor',
      'NIF',
      'F.Registro',
      'Importe total',
      'Num.Factura',
      'Año',
      'R.C.F',
      'F.Factura',
      'Contrato AD',
      'Op. Contable',
      'F.Contable',
      'Pte. Aplicar',
      'C.gestor',
      'Estado'
    ]], { origin: 'A2' });
    XLSX.utils.sheet_add_json(worksheet, exportRows, { origin: 'A3', skipHeader: true });

    this.applyExcelCurrencyFormat(worksheet, exportRows.length);

    worksheet['!cols'] = [
      { wch: 10 },
      { wch: 12 },
      { wch: 40 },
      { wch: 20 },
      { wch: 15 },
      { wch: 15 },
      { wch: 20 },
      { wch: 10 },
      { wch: 10 },
      { wch: 15 },
      { wch: 8 },
      { wch: 20 },
      { wch: 15 },
      { wch: 15 },
      { wch: 10 },
      { wch: 15 }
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
      'Facturas_contabilizadas.xlsx'
    );
  }

  //detail grid functions
  selectedFacturas: any = null;
  showDetails(familia: any) {
    this.limpiarMEssages();
    this.selectedFacturas = familia;
    if (this.selectedFacturas.facfre) {
      this.selectedFacturas.facfre = this.datePipe.transform(this.selectedFacturas.facfre, 'yyyy-MM-dd');
    }

    this.openAlbarnaes();
  }

  closeDetails() {
    this.selectedFacturas = null;
    this.limpiarMEssages();
  }

  buscarOpGrid: boolean = false;
  openBuscarOp() {
    this.limpiarMEssages();
    this.buscarOpGrid = true;
  }

  closeBuscarOp() {
    this.limpiarMEssages();
    this.buscarOpGrid = false;
  }

  facturaConsultada: any = [];
  consultaTableError: string = '';
  showDataGrid: boolean = false;
  isLoadingData: boolean = false;
  launchOp() {
    const payload: any = {
      "org": this.WSorg,
      "ent": this.WSent,
      "eje": this.eje,
      "usu": environment.sicalUsername,
      "pwd": environment.sicalPassword,
      "publicKey": environment.sicalPublicKey,
      "tipoRegistro": this.selectedFacturas.factdc,
      "annoRegistro": this.selectedFacturas.facann,
      "numRegistro": this.selectedFacturas.facfac,
    }

    this.isLoadingData = true;
    this.http.post<any[]>(`${environment.backendUrl}/api/facturas/consulta`, payload).subscribe({
      next: (res) => {
        this.isLoadingData = false;
        this.buscarOpGrid = false;
        this.pageConsulta = 0;
        this.facturaConsultada = res;
        this.showDataGrid = true;
      },
      error: (err) => {
        this.isLoadingData = false;
        this.buscarOpGrid = false;
        this.consultaTableError = err.error?.error || err.error || 'Erreur lors de la consultation de la facture.';
        this.showDataGrid = true;
      }
    });
  }
  pageConsulta = 0;
  get paginatedData(): any[] {if (!this.facturaConsultada || this.facturaConsultada.length === 0) return []; const start = this.pageConsulta * this.pageSize; return this.facturaConsultada.slice(start, start + this.pageSize);}
  get totalPagesData(): number {return Math.max(1, Math.ceil((this.facturaConsultada?.length ?? 0) / this.pageSize));}
  prevPageData(): void {if (this.pageConsulta > 0) this.pageConsulta--;}
  nextPageData(): void {if (this.pageConsulta < this.totalPagesData - 1) this.pageConsulta++;}
  goToPageData(event: any): void { const inputPage = Number(event.target.value); 
    if (inputPage >= 1 && inputPage <= this.totalPagesData) {this.pageConsulta = inputPage - 1;}
  }

  closeDataGrid() {
    this.limpiarMEssages();
    this.closeBuscarOp();
    this.showDataGrid = false;
    this.facturaConsultada = [];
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

  //misc
  limpiarMEssages() {
    this.facturaSuccesss = '';
    this.facturaError = '';
    this.consultaTableError = '';
  }
}