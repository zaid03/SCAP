import { Component, HostListener } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { SidebarComponent } from '../sidebar/sidebar.component';

import * as XLSX from 'xlsx';
import { saveAs } from 'file-saver';
import jsPDF from 'jspdf';
import autoTable from 'jspdf-autotable';
import { environment } from '../../environments/environment';

@Component({
  selector: 'app-subfamilia',
  standalone: true,
  imports: [ CommonModule ,FormsModule, SidebarComponent],
  templateUrl: './subfamilia.component.html',
  styleUrls: ['./subfamilia.component.css']
})
export class SubfamiliaComponent {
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
  subfamilias: any[] = [];
  page = 0;
  pageSize = 20;

  ngOnInit():void {
    this.limpiarMessages();
    const entidad = sessionStorage.getItem('Entidad');
    if (entidad) {
      const parsed = JSON.parse(entidad);
      this.entcod = parsed.ENTCOD;
    }

    if (!entidad || this.entcod === null) {
      sessionStorage.clear();
      alert('Debes iniciar sesión para acceder a esta página.');
      this.router.navigate(['/login']);
      return;
    }
    this.fetchSubFamilias();
    this.fetchItemsAmount();
    this.fetchAlmacenajes();
  }

  //main table functions
  subfamiliaSuccess: string = '';
  subfamiliaError: string = '';
  isLoading: boolean = false;
  totalPages: number = 0;
  searchTerm: string = '';
  isSearching: boolean = false;
  fetchSubFamilias() {

    let params = `ent=${this.entcod}&page=${this.page}`;

    if (this.isSearching) {
      if (this.searchTerm) params += `&searchTerm=${encodeURIComponent(this.searchTerm)}`;
    }

    if (this.sortColumn) {
      params += `&sort=${encodeURIComponent(this.sortColumn)}`;
      params += `&direction=${this.sortDirection}`;
    }
    let url = `${environment.backendUrl}/api/asu/consulta-subfamilias?${params}`;

    this.isLoading = true;
    this.http.get<any>(url).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.subfamilias = res; 
      },
      error: (err) => {
        this.subfamilias = []; 
        this.isLoading = false;
        this.subfamiliaError = err.error.error ?? err.error;
      }
    })
  }

  search() {
    const hasFilters = this.searchTerm.trim() !== '';

    this.isSearching = hasFilters;
    this.page = 0;
    this.sortColumn = '';
    this.fetchSubFamilias();
    this.fetchItemsAmount();
  }

  limpiarSearch() {
    this.limpiarMessages();
    this.isSearching = false;
    this.page = 0;
    this.sortColumn = '';
    this.sortDirection = 'asc';
    this.searchTerm = '';
    this.fetchSubFamilias();
    this.fetchItemsAmount();
  }
  fetchItemsAmount() {
    let params = `ent=${this.entcod}`;
    if (this.searchTerm) params += `&searchTerm=${encodeURIComponent(this.searchTerm)}`;
    this.http.get<any>(`${environment.backendUrl}/api/asu/count-subfamilias?${params}`).subscribe({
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
      this.fetchSubFamilias();
    } 
  }
  nextPage(): void {
    if (this.page < this.totalPages - 1) {
      this.page++;
      this.fetchSubFamilias();
    }
  }
  goToPage(event: any): void {
    const requestedPage = Number(event.target.value) - 1;

    if (
      requestedPage >= 0 &&
      requestedPage < this.totalPages
    ) {
      this.page = requestedPage;
      this.fetchSubFamilias();
    }
  }

  sortField: 'afacod' | 'asucod' | 'asudes' | 'asueco' | 'mtades' | null = null;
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
    this.fetchSubFamilias();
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

  private buildPdfRows(rows: any[]): any[] {
    return rows.map(row => ({
      afacod: row.afacod ?? '',
      asucod: row.asucod ?? '',
      asudes: row.asudes ?? '',
      asueco: row.asueco ?? '',
      mtades: row.mta?.mtades ?? ''
    }));
  }

  fetchExportPage(page: number, pageSize: number): Promise<any[]> {
    let params =
      `ent=${this.entcod}&page=${page}&size=${pageSize}`;

    if (this.isSearching) {
      if (this.searchTerm) params += `&searchTerm=${encodeURIComponent(this.searchTerm)}`;
    }

    if (this.sortColumn) {
      params += `&sort=${encodeURIComponent(this.sortColumn)}`;
      params += `&direction=${this.sortDirection}`;
    }

    return new Promise((resolve, reject) => {
      this.http.get<any[]>(
        `${environment.backendUrl}/api/asu/consulta-subfamilias?${params}`
      ).subscribe({
        next: resolve,
        error: reject
      });
    });
  }

  totalRowCount: number = 0;
  async downloadPdf(): Promise<void> {
    this.limpiarMessages();
    if (!this.totalRowCount) {
      this.subfamiliaError = 'No hay datos para exportar.';
      return;
    }
    const doc = new jsPDF({
      orientation: 'landscape',
      unit: 'mm',
      format: 'a4'
    });

    const columns = [
      { header: 'Familia', dataKey: 'afacod' },
      { header: 'Subfamilia', dataKey: 'asucod' },
      { header: 'Descripción', dataKey: 'asudes' },
      { header: 'Económica', dataKey: 'asueco'},
      { header: 'Tipo de almacenaje', dataKey: 'mtades' }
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
        styles: { font: 'helvetica', fontSize: 12 },
        tableWidth,
        margin: { left: sideMargin, right: sideMargin },
        headStyles: {
          fillColor: [240, 240, 240],
          textColor: [33, 53, 71],
          fontStyle: 'bold',
          halign: 'center'
        },
        showHead: 'everyPage',
        didDrawPage: () => {
          doc.setFontSize(10);
        }
      });
    }

    doc.save('subfamilias.pdf');
  }

  async downloadExcel(): Promise<void> {
    this.limpiarMessages();

    if (!this.totalRowCount) {
      this.subfamiliaError = 'No hay datos para exportar.';
      return;
    }

    const exportPageSize = 2000;
    const totalExportPages = Math.ceil(
      this.totalRowCount / exportPageSize
    );

    const headers = [
      'Familia',
      'Subfamilia',
      'Descripción',
      'Económica',
      'Tipo de almacenaje'
    ];

    const exportRows: any[][] = [];

    for (let page = 0; page < totalExportPages; page++) {
      const rows = await this.fetchExportPage(page, exportPageSize);

      for (const row of rows) {
        exportRows.push([
          row.afacod ?? '',
          row.asucod ?? '',
          row.asudes ?? '',
          row.asueco ?? '',
          row.mta.mtades ?? ''
        ]);
      }
    }

    if (!exportRows.length) {
      this.subfamiliaError = 'No hay datos para exportar.';
      return;
    }

    const worksheet = XLSX.utils.aoa_to_sheet([
      ['Listado de subfamilias'],
      headers,
      ...exportRows
    ]);

    worksheet['!merges'] = [
      { s: { r: 0, c: 0 }, e: { r: 0, c: 3 } }
    ];

    worksheet['!cols'] = [
      { wch: 15 },
      { wch: 15 },
      { wch: 45 },
      { wch: 15 },
      { wch: 18 }
    ];

    const workbook = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(workbook, worksheet, 'Albaranes');

    const buffer = XLSX.write(workbook, {
      bookType: 'xlsx',
      type: 'array',
      cellStyles: true
    });

    saveAs(
      new Blob([buffer], {
        type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
      }),
      'subfamilias.xlsx'
    );
  }

  //details grid
  selectedSubfamilias: any = null;
  showDetails(subfamilia: any) {
    this.limpiarMessages();
    this.selectedSubfamilias = subfamilia;
    this.tempFamilia = subfamilia;
    this.selecetedAlmacenaje = subfamilia.mtacod ?? null;
  }

  closeDetails() {
    this.limpiarMessages();
    this.selectedSubfamilias = null;
    this.tempFamilia = [];
  }

  closeDetailsSure() {if (this.isUpdate) {return;} 
    else {this.closeDetails();}
  }

  almacenajes: any = [];
  selecetedAlmacenaje: number | null = null;
  fetchAlmacenajes() {
    this.http.get(`${environment.backendUrl}/api/mta/all-mta/${this.entcod}`).subscribe({
      next: (res) => {
        this.almacenajes = res;
      },
      error: (err) => {
        console.warn(err.error.error ?? err.error);
      }
    })
  }

  subfamiliaDetailsError: string = '';
  subfamiliaDetailsSuccess: string = '';
  tempFamilia: any = {};
  isUpdate: boolean = false;
  backupData: any = [];
  modificar() {
    this.isUpdate = true;
    this.backupData = this.selectedSubfamilias ? { ...this.selectedSubfamilias } : {};
  }

  cancelar() {
    this.isUpdate = false;
    this.tempFamilia = { ...this.backupData };
  }

  updateSuccess() {
    this.isUpdate = false;
    this.allowToUpdate = false;
  }

  allowToUpdate: boolean = false;
  isUpdateAllowed(description: string, economica: string) {
    if (this.allowToUpdate) {
      this.updateSubfamilia(description, economica);
    } else {
      return;
    }
  }

  isUpdating: boolean = false;
  updateSubfamilia(description: string, economica: string) {
    const afacod = this.selectedSubfamilias.afacod;
    const asucod = this.selectedSubfamilias.asucod;
    const asudes = description;
    const asueco = economica;
    
    if (!afacod || !asucod || !asudes || !asueco || !this.selecetedAlmacenaje) {
      this.subfamiliaDetailsError = 'Faltan datos requiridos';
      return;
    }

    const payload = {
      'ASUDES': asudes,
      'ASUECO': asueco,
      'MTACOD': this.selecetedAlmacenaje
    }

    this.isUpdating = true;
    this.http.patch(`${environment.backendUrl}/api/asu/update-subfamilia/${this.entcod}/${afacod}/${asucod}`, payload).subscribe({
      next: (res) => {
        this.isUpdating = false;
        this.subfamiliaDetailsSuccess = 'Subfamilia actualizada exitosamente'
        this.updateSuccess();
      },
      error: (err) => {
        this.isUpdating = false;
        this.subfamiliaDetailsError = err.error.error ?? err.error;
      }
    })
  }

  numberOnly(event: Event) {
    const input = event.target as HTMLInputElement;
    input.value = input.value.replace(/\D/g, '');
  }

  //misc
  limpiarMessages() {
    this.subfamiliaSuccess = '';
    this.subfamiliaError = '';
    this.subfamiliaDetailsError = '';
    this.subfamiliaDetailsSuccess = '';
  }

}