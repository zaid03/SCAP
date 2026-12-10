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

    if (cge){ const parsed = JSON.parse(cge); this.centroGestor = parsed.value; this.backupCge = this.centroGestor}
    if (entidad) {const parsed = JSON.parse(entidad); this.entcod = parsed.ENTCOD;}
    if (eje) {const parsed = JSON.parse(eje); this.eje = parsed.eje;}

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
    const hasFilters = this.main_search.trim() !== '' || this.fechaTipo.trim() !== '' || this.fromDate.trim() !== '' || this.toDate.trim() !== '';

    this.isSearching = hasFilters;
    this.page = 0;
    this.sortColumn = '';
    this.fetchFacturas();
    this.fetchItemsAmount();
  }

  limpiarSearch() {
    this.limpiarMEssages();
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

  totalRowCount: number = 0;


  //misc 
  limpiarMEssages() {
    this.mainFacturaSuccess = '';
    this.mainFacturaError = '';
  }
}