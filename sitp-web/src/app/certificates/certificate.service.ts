import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API_URL } from '../core/api-url';

export interface PublicCertificate {
  serial: string;
  holderName: string;
  courseTitle: string;
  issuedAt: string;
  institutionLine: string;
  certificateTitle: string;
  signatoryName: string;
  signatoryTitle: string;
  footerNote: string | null;
  signatureUrl: string | null;
  logoUrl: string | null;
  logoMode: string;
  valid: boolean;
}

export interface MyCertificate {
  id: number;
  serial: string;
  courseTitle: string;
  issuedAt: string;
}

@Injectable({ providedIn: 'root' })
export class PublicCertificateService {
  private http = inject(HttpClient);

  get(serial: string) {
    return this.http.get<PublicCertificate>(
      `${API_URL}/public/certificates/${encodeURIComponent(serial)}`,
    );
  }

  mine() {
    return this.http.get<MyCertificate[]>(`${API_URL}/certificates/mine`);
  }
}
