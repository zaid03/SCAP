import { Component, HostListener} from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { CommonModule, JsonPipe } from '@angular/common';
import { SidebarComponent } from '../sidebar/sidebar.component';

import jsPDF from 'jspdf';
import autoTable from 'jspdf-autotable';
import { environment } from '../../environments/environment';
import * as XLSX from 'xlsx';
import { saveAs } from 'file-saver';

@Component({
  selector: 'app-consulta-analitica-solicitudes',
  standalone: true,
  imports: [ CommonModule ,FormsModule, SidebarComponent],
  templateUrl: './consulta-analitica-solicitudes.component.html',
  styleUrls: ['./consulta-analitica-solicitudes.component.css']
})
export class ConsultaAnaliticaSolicitudesComponent {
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

  constructor(private http: HttpClient, private router: Router) {}

  //global variables
  private entcod: number | null = null;
  public eje: number | null = null;
  solicitudes: any[] = [];
  currentMonth: number = new Date().getMonth() + 1;
  page = 0;
  pageSize = 20;
  isLoading: boolean = false;
  solicitudesError: string = '';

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

    this.fetchSolicitudes();
  }

  fetchSolicitudes() {
    this.isLoading = true;
    this.http.get<any>(`${environment.backendUrl}/api/mma/solicitudes-all/${this.entcod}/${this.eje}/${this.currentMonth}`).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.solicitudes = res;
        this.updatePagination();
      },
      error: (err) => {
        this.isLoading = false;
        this.solicitudesError = err.error.error || err.error;
      }
    })
  }
  private updatePagination(): void {const total = this.totalPages;
    if (total === 0) {this.page = 0; return;}
    if (this.page >= total) {this.page = total - 1;}
  }
  get paginatedSolicitudes(): any[] {if (!this.solicitudes || this.solicitudes.length === 0) return []; const start = this.page * this.pageSize; return this.solicitudes.slice(start, start + this.pageSize);}
  get totalPages(): number {return Math.max(1, Math.ceil((this.solicitudes?.length ?? 0) / this.pageSize));}
  prevPage(): void {if (this.page > 0) this.page--;}
  nextPage(): void {if (this.page < this.totalPages - 1) this.page++;}
  goToPage(event: any): void {const inputPage = Number(event.target.value); if (inputPage >= 1 && inputPage <= this.totalPages) {this.page = inputPage - 1;}}

  //main table functions
  sortField: 'eje' | 'mmanum' | 'depcod' | 'mag.depcod' | 'artcod' | 'mmauni' | 'mmapre' | 'calculateImporte' | null = null;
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

    this.solicitudes.sort((a, b) => {
      let comparison: number;

      if (['mmauni', 'mmapre', 'calculateImporte'].includes(this.sortColumn)) {
        const getNumericValue = (row: any): number => {
          if (this.sortColumn === 'calculateImporte') {
            return Number(row.mmauni ?? 0) * Number(row.mmapre ?? 0);
          }
          return Number(row[this.sortColumn] ?? 0);
        };
        comparison = getNumericValue(a) - getNumericValue(b);
      } else {
        const getTextValue = (row: any): string => {
          if (this.sortColumn === 'mag.depcod') return String(row.mag?.depcod ?? '').toUpperCase();
          if (this.sortColumn === 'eje') return `${this.currentMonth}/${this.eje ?? ''}`;
          return String(row[this.sortColumn] ?? '').toUpperCase();
        };
        comparison = getTextValue(a).localeCompare(getTextValue(b));
      }

      return this.sortDirection === 'asc' ? comparison : -comparison;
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

  calculateImporte(mmauni: number, mmapre: number) {
    if (!mmapre && !mmauni) {return;}
    return mmauni * mmapre;
  }

  onMonthChange(month: number): void {
    if (month < 1 || month > 12) return;

    this.page = 0;
    this.fetchSolicitudes();
  }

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
    const currencyColumns = [6, 7];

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

    const source = this.solicitudes;
    if (!source?.length) {
      this.solicitudesError = 'No hay datos para exportar.';
      return;
    }

    const rows = source.map((row: any) => ({
      eje: this.currentMonth + "/" + this.eje,
      mmanum: row.mmanum ?? '',
      depcod: row.depcod ?? '',
      depalm: row.mag.depcod ?? '',
      artcod: row.artcod ?? '',
      mmauni: row.mmauni ?? '',
      mmapre: this.formatCurrency(row.mmapre) ?? '',
      importe: this.formatCurrency(this.calculateImporte(row.mmauni, row.mmapre))
    }));

    const columns = [
      { header: 'Ejer/Periodo', dataKey: 'eje' },
      { header: 'Número', dataKey: 'mmanum' },
      { header: 'Cód.C.Gestor', dataKey: 'depcod' },
      { header: 'C.Almacén', dataKey: 'depalm' },
      { header: 'Artículo', dataKey: 'artcod' },
      { header: 'Unidades', dataKey: 'mmauni' },
      { header: 'Precio', dataKey: 'mmapre' },
      { header: 'Importe total', dataKey: 'importe' }
    ];

    const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' });
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(14);
    doc.text('Consulta analítica de solicitudes', 40, 40);

    autoTable(doc, {
      startY: 60,
      head: [columns.map(col => col.header)],
      body: rows.map(row => columns.map(col => row[col.dataKey as keyof typeof row] ?? '')),
      styles: { font: 'helvetica', fontSize: 10, cellPadding: 6 },
      headStyles: { fillColor: [240, 240, 240], textColor: 33, fontStyle: 'bold' },
      didParseCell: (data) => {
        if (data.section === 'body' && [1, 5, 6, 7].includes(data.column.index)) {
          data.cell.styles.halign = 'right';
        }
      },
      columnStyles: {
        eje: { cellWidth: 20 },
        mmanum: { cellWidth: 20 },
        depcod: { cellWidth: 20 },
        depalm: { cellWidth: 20 },
        artcod: { cellWidth: 20 },
        mmauni: { cellWidth: 20 },
        mmapre: { cellWidth: 20 },
        importe: { cellWidth: 20 }
      }
    });

    doc.save('Consulta_analítica_de_solicitudes.pdf');
  }

  downloadExcel() {
    this.limpiarMEssages();
    const rows = this.solicitudes;
    if (!rows || rows.length === 0) {
      this.solicitudesError = 'No hay datos para exportar.';
      return;
    }

    const exportRows = rows.map(row => ({
      eje: this.currentMonth + "/" + this.eje,
      mmanum: row.mmanum ?? '',
      depcod: row.depcod ?? '',
      depalm: row.mag.depcod ?? '',
      artcod: row.artcod ?? '',
      mmauni: row.mmauni ?? '',
      mmapre: this.formatCurrency(row.mmapre) ?? '',
      importe: this.formatCurrency(this.calculateImporte(row.mmauni, row.mmapre))
    }));
  
    const worksheet = XLSX.utils.aoa_to_sheet([]);
    XLSX.utils.sheet_add_aoa(worksheet, [['Consulta analítica de almacenes']], { origin: 'A1' });
    worksheet['!merges'] = [{ s: { r: 0, c: 0 }, e: { r: 0, c: 3 } }];
    XLSX.utils.sheet_add_aoa(worksheet, [['Ejer/Periodo', 'Número', 'Cód.C.Gestor', 'C.Almacén', 'Artículo', 'Unidades', 'Precio', 'Importe total']], { origin: 'A2' });
    XLSX.utils.sheet_add_json(worksheet, exportRows, { origin: 'A3', skipHeader: true });

    worksheet['!cols'] = [
      { wch: 20 },
      { wch: 20 },
      { wch: 20 },
      { wch: 20 },
      { wch: 20 },
      { wch: 20 },
      { wch: 20 },
      { wch: 20 }
    ];
  
    this.applyExcelCurrencyFormat(worksheet, exportRows.length);
    const workbook = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(workbook, worksheet, 'Solicitudes');
    const buffer = XLSX.write(workbook, { bookType: 'xlsx', type: 'array' });
    saveAs(
      new Blob([buffer], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }),
      'Consulta_analítica_de_soliciudes.xlsx'
    );
  }

  //misc
  limpiarMEssages() {
    this.solicitudesError = '';
  }
}