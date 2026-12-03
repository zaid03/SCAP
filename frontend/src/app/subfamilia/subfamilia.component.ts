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
    this.fetchSubFamilias()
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

  
  
  totalRowCount: number = 0;
  //misc
  limpiarMessages() {
    this.subfamiliaSuccess = '';
    this.subfamiliaError = '';
  }

}