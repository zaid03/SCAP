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
  }

  //main table functions
  subfamiliaSuccess: string = '';
  subfamiliaError: string = '';
  isLoading: boolean = false;
  fetchSubFamilias() {

    // this.isLoading = true;
  }
  get paginatedSubFamilias(): any[] {
    if (!this.subfamilias || this.subfamilias.length === 0) return [];
    const start = this.page * this.pageSize;
    return this.subfamilias.slice(start, start + this.pageSize);
  }
  get totalPages(): number {return Math.max(1, Math.ceil((this.subfamilias?.length ?? 0) / this.pageSize));}
  prevPage(): void {if (this.page > 0) this.page--;}
  nextPage(): void {if (this.page < this.totalPages - 1) this.page++;}
  goToPage(event: any): void {
    const inputPage = Number(event.target.value);
    if (inputPage >= 1 && inputPage <= this.totalPages) {this.page = inputPage - 1;}
  }

  private defaultFamilias: any[] = [];
  sortField: 'afacod' | 'asucod' | 'asudes' | 'asueco' | 'mtades' | null = null;
  sortDirection: 'asc' | 'desc' = 'asc';
  toggleSort(field: 'afacod' | 'asucod' | 'asudes' | 'asueco' | 'mtades'): void {
    if (this.sortField !== field) {
      this.sortField = field;
      this.sortDirection = 'asc';
      this.defaultFamilias = [...this.subfamilias];
    } else if (this.sortDirection === 'asc') {
      this.sortDirection = 'desc';
    } else {
      this.sortField = null;
      this.sortDirection = 'asc';
      this.subfamilias = [...this.defaultFamilias];
      this.page = 0;
      return;
    }

    this.applySort();
  }

  private applySort(): void {
    if (!this.sortField) {
      return;
    }

    const base = [...this.defaultFamilias];
    const sorted = base.sort((a, b) => {
      let aVal = a[this.sortField!];
      let bVal = b[this.sortField!];

      if (this.sortField === 'afacod') {
        const aNum = Number(aVal);
        const bNum = Number(bVal);
        const bothNumeric = !isNaN(aNum) && !isNaN(bNum);

        if (bothNumeric) {
          return this.sortDirection === 'asc' ? aNum - bNum : bNum - aNum;
        } else {
          aVal = (aVal ?? '').toString().toUpperCase();
          bVal = (bVal ?? '').toString().toUpperCase();
          return this.sortDirection === 'asc'
            ? aVal.localeCompare(bVal)
            : bVal.localeCompare(aVal);
        }
      }

      // if (this.sortField === 'afades') {
      //   aVal = (aVal ?? '').toString().toUpperCase();
      //   bVal = (bVal ?? '').toString().toUpperCase();
      //   return this.sortDirection === 'asc'
      //     ? aVal.localeCompare(bVal)
      //     : bVal.localeCompare(aVal);
      // }

      aVal = (aVal ?? '').toString().toUpperCase();
      bVal = (bVal ?? '').toString().toUpperCase();
      return this.sortDirection === 'asc'
        ? aVal.localeCompare(bVal)
        : bVal.localeCompare(aVal);
    });

    this.subfamilias = sorted;
    this.page = 0;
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

  //misc
  limpiarMessages() {
    this.subfamiliaSuccess = '';
    this.subfamiliaError = '';
  }

}