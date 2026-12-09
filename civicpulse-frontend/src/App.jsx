import React, { useState, useEffect, useMemo, useCallback, useRef, createContext, useContext } from 'react';
import {
  MapPin,
  PlusCircle,
  FileText,
  CheckCircle2,
  Clock,
  AlertCircle,
  Search,
  Filter,
  ChevronRight,
  ChevronLeft,
  User,
  Users,
  Building2,
  ShieldCheck,
  BarChart3,
  Map as MapIcon,
  LogOut,
  LogIn,
  UserPlus,
  Camera,
  Upload,
  Star,
  RotateCcw,
  Edit3,
  Trash2,
  X,
  Check,
  Sparkles,
  CopyCheck,
  RefreshCw,
  ArrowLeft,
  SlidersHorizontal,
  Info,
  Lock,
  Phone,
  Mail,
  Send,
  Eye,
  Menu,
  Layers
} from 'lucide-react';

/**
 * ============================================================================
 * CIVICPULSE AI — PRODUCTION CIVIC SERVICES FRONTEND
 * ============================================================================
 * Built strictly against the verified Spring Boot backend contract:
 * - Auth: POST /api/v1/auth/login, POST /api/v1/auth/register
 * - Users: GET/PUT /api/v1/users/me, PUT /api/v1/users/me/password,
 *          ADMIN: GET/POST /api/v1/users, PATCH /api/v1/users/{id}/role|status
 * - Departments: GET/POST/PUT /api/v1/departments, officers, workload
 * - Complaints: POST /api/v1/complaints (multipart: `data` JSON + `images` files),
 *               GET /api/v1/complaints/me (CITIZEN), GET /api/v1/complaints (STAFF),
 *               GET/PUT /api/v1/complaints/{id}, POST .../withdraw,
 *               PATCH .../classification (ADMIN), GET .../history,
 *               GET/POST .../attachments, GET .../attachments/{attId}/file (Bearer blob)
 * - Lifecycle: POST /api/v1/complaints/{id}/status
 * - Assignments: POST /api/v1/complaints/{id}/assignments(/reassign) (ADMIN), GET (STAFF)
 * - AI & Duplicates (ADMIN ONLY): GET .../ai-prediction, POST .../reanalyze,
 *               PUT .../ai-prediction/review, GET .../duplicates, PUT .../duplicates/{linkId}/review
 * - Resolution & Feedback: POST/GET .../evidence, GET .../evidence/{evId}/file (Bearer blob),
 *               PUT .../evidence/{evId}/review (ADMIN), POST/GET .../feedback, POST .../reopen
 * - Locations (ADMIN & OFFICER ONLY): GET /api/v1/locations/complaints, /hotspots
 * - Analytics (ADMIN & OFFICER ONLY): /summary, /by-category, /by-department,
 *               /by-priority, /resolution-time, /trends, /geo-distribution
 * ============================================================================
 */

// --- EXACT BACKEND ENUMS & METADATA ---

const CATEGORIES = [
  { value: 'ROAD_DAMAGE', label: 'Road Damage & Potholes', color: '#d97706', badge: 'bg-amber-50 text-amber-800 border-amber-200' },
  { value: 'GARBAGE', label: 'Garbage & Waste', color: '#059669', badge: 'bg-emerald-50 text-emerald-800 border-emerald-200' },
  { value: 'WATER_SUPPLY', label: 'Water Supply', color: '#0284c7', badge: 'bg-sky-50 text-sky-800 border-sky-200' },
  { value: 'DRAINAGE', label: 'Drainage & Sewage', color: '#0d9488', badge: 'bg-teal-50 text-teal-800 border-teal-200' },
  { value: 'STREETLIGHT', label: 'Streetlights', color: '#7c3aed', badge: 'bg-purple-50 text-purple-800 border-purple-200' },
  { value: 'SANITATION', label: 'Public Sanitation', color: '#16a34a', badge: 'bg-green-50 text-green-800 border-green-200' },
  { value: 'OTHER', label: 'Other Civic Issue', color: '#475569', badge: 'bg-slate-100 text-slate-700 border-slate-200' }
];

const PRIORITIES = [
  { value: 'LOW', label: 'Low', badge: 'bg-slate-100 text-slate-700 border-slate-200' },
  { value: 'MEDIUM', label: 'Medium', badge: 'bg-sky-50 text-sky-700 border-sky-200' },
  { value: 'HIGH', label: 'High', badge: 'bg-amber-50 text-amber-800 border-amber-200' },
  { value: 'CRITICAL', label: 'Critical', badge: 'bg-rose-50 text-rose-800 border-rose-200' }
];

const STATUS_META = {
  SUBMITTED: { label: 'Submitted', badge: 'bg-blue-50 text-blue-700 border-blue-200', dot: 'bg-blue-500' },
  UNDER_REVIEW: { label: 'Under Review', badge: 'bg-indigo-50 text-indigo-700 border-indigo-200', dot: 'bg-indigo-500' },
  ASSIGNED: { label: 'Assigned', badge: 'bg-teal-50 text-teal-700 border-teal-200', dot: 'bg-teal-500' },
  IN_PROGRESS: { label: 'In Progress', badge: 'bg-amber-50 text-amber-800 border-amber-200', dot: 'bg-amber-500' },
  RESOLVED: { label: 'Resolved', badge: 'bg-emerald-50 text-emerald-700 border-emerald-200', dot: 'bg-emerald-500' },
  CLOSED: { label: 'Closed', badge: 'bg-slate-100 text-slate-700 border-slate-300', dot: 'bg-slate-500' },
  REJECTED: { label: 'Withdrawn / Rejected', badge: 'bg-rose-50 text-rose-700 border-rose-200', dot: 'bg-rose-500' },
  REOPENED: { label: 'Reopened', badge: 'bg-orange-50 text-orange-800 border-orange-200', dot: 'bg-orange-500' }
};

const ALL_STATUSES = Object.keys(STATUS_META);

const getCategoryMeta = (val) => CATEGORIES.find((c) => c.value === val) || CATEGORIES[6];
const getPriorityMeta = (val) => PRIORITIES.find((p) => p.value === val) || PRIORITIES[1];
const getStatusMeta = (val) => STATUS_META[val] || STATUS_META.SUBMITTED;

function formatDateTime(iso) {
  if (!iso) return '—';
  try {
    return new Intl.DateTimeFormat('en-IN', {
      dateStyle: 'medium',
      timeStyle: 'short'
    }).format(new Date(iso));
  } catch {
    return iso;
  }
}

function formatBytes(bytes) {
  if (!bytes && bytes !== 0) return '';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

// --- CENTRALIZED API CLIENT (Matches Spring Boot DTOs, Params, & Errors) ---

const DEFAULT_API_BASE =
  (typeof import.meta !== 'undefined' && import.meta.env && import.meta.env.VITE_API_BASE_URL) ||
  'http://localhost:8080/api/v1';

class ApiClientError extends Error {
  constructor(apiError, fallbackStatus) {
    super(apiError?.message || `Request failed with status ${fallbackStatus}`);
    this.status = apiError?.status || fallbackStatus;
    this.code = apiError?.code || 'INTERNAL_ERROR';
    this.fieldErrors = apiError?.fieldErrors || [];
  }
}

function buildQueryString(params = {}) {
  const sp = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') return;
    if (Array.isArray(value)) {
      value.forEach((v) => {
        if (v !== undefined && v !== null && v !== '') sp.append(key, String(v));
      });
    } else {
      sp.append(key, String(value));
    }
  });
  const qs = sp.toString();
  return qs ? `?${qs}` : '';
}

function createCivicPulseClient(getBaseUrl, getToken, onUnauthorized) {
  async function request(path, { method = 'GET', params, body, isMultipart = false, responseType = 'json', skipAuthHandler = false } = {}) {
    const base = getBaseUrl().replace(/\/+$/, '');
    const cleanPath = path.startsWith('/') ? path : `/${path}`;
    const url = `${base}${cleanPath}${buildQueryString(params)}`;

    const headers = { Accept: responseType === 'blob' ? '*/*' : 'application/json' };
    const token = getToken();
    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }
    if (body && !isMultipart) {
      headers['Content-Type'] = 'application/json';
    }

    let res;
    try {
      res = await fetch(url, {
        method,
        headers,
        body: body ? (isMultipart ? body : JSON.stringify(body)) : undefined
      });
    } catch {
      throw new ApiClientError(
        {
          status: 0,
          code: 'NETWORK_ERROR',
          message: `Cannot reach CivicPulse API at ${base}. Verify the Spring Boot server is running and CORS allows this origin.`
        },
        0
      );
    }

    if (res.status === 401 && onUnauthorized && !skipAuthHandler) {
      onUnauthorized();
    }

    if (!res.ok) {
      let errPayload = null;
      try {
        errPayload = await res.json();
      } catch {
        errPayload = { status: res.status, message: res.statusText || 'Unexpected server error' };
      }
      throw new ApiClientError(errPayload, res.status);
    }

    if (res.status === 204) return null;
    if (responseType === 'blob') return await res.blob();
    return await res.json();
  }

  return {
    // 4.2 Auth
    login: (payload) => request('/auth/login', { method: 'POST', body: payload, skipAuthHandler: true }),
    register: (payload) => request('/auth/register', { method: 'POST', body: payload, skipAuthHandler: true }),

    // 4.3 Users
    getMe: () => request('/users/me'),
    updateMe: (payload) => request('/users/me', { method: 'PUT', body: payload }),
    changePassword: (payload) => request('/users/me/password', { method: 'PUT', body: payload }),
    listUsers: (params) => request('/users', { params }),
    createUser: (payload) => request('/users', { method: 'POST', body: payload }),
    updateUserRole: (id, payload) => request(`/users/${id}/role`, { method: 'PATCH', body: payload }),
    updateUserStatus: (id, payload) => request(`/users/${id}/status`, { method: 'PATCH', body: payload }),

    // 4.4 Departments
    listDepartments: (activeOnly = false) => request('/departments', { params: { activeOnly } }),
    createDepartment: (payload) => request('/departments', { method: 'POST', body: payload }),
    updateDepartment: (id, payload) => request(`/departments/${id}`, { method: 'PUT', body: payload }),
    assignOfficerToDept: (deptId, userId) =>
      request(`/departments/${deptId}/officers`, { method: 'POST', body: { userId } }),
    listDepartmentOfficers: (deptId) => request(`/departments/${deptId}/officers`),
    getDepartmentWorkload: (deptId) => request(`/departments/${deptId}/workload`),

    // 4.5 Complaints & Attachments
    createComplaint: (dataObj, imageFiles = []) => {
      const fd = new FormData();
      fd.append('data', new Blob([JSON.stringify(dataObj)], { type: 'application/json' }));
      imageFiles.forEach((file) => fd.append('images', file));
      return request('/complaints', { method: 'POST', body: fd, isMultipart: true });
    },
    listMyComplaints: (params) => request('/complaints/me', { params }),
    listComplaints: (params) => request('/complaints', { params }),
    getComplaint: (id) => request(`/complaints/${id}`),
    updateComplaint: (id, payload) => request(`/complaints/${id}`, { method: 'PUT', body: payload }),
    withdrawComplaint: (id, reason) =>
      request(`/complaints/${id}/withdraw`, { method: 'POST', body: reason ? { reason } : {} }),
    updateClassification: (id, payload) =>
      request(`/complaints/${id}/classification`, { method: 'PATCH', body: payload }),
    getComplaintHistory: (id) => request(`/complaints/${id}/history`),
    listAttachments: (id) => request(`/complaints/${id}/attachments`),
    uploadAttachments: (id, imageFiles) => {
      const fd = new FormData();
      imageFiles.forEach((f) => fd.append('images', f));
      return request(`/complaints/${id}/attachments`, { method: 'POST', body: fd, isMultipart: true });
    },
    fetchAuthenticatedBlob: (relativeOrFullUrl) => {
      // Converts `/api/v1/complaints/1/attachments/2/file` to path relative to base
      const clean = relativeOrFullUrl.replace(/^https?:\/\/[^/]+/, '').replace(/^\/api\/v1/, '');
      return request(clean, { responseType: 'blob' });
    },

    // 4.6 Lifecycle
    changeStatus: (id, payload) => request(`/complaints/${id}/status`, { method: 'POST', body: payload }),

    // 4.7 Assignments
    assignComplaint: (id, payload) => request(`/complaints/${id}/assignments`, { method: 'POST', body: payload }),
    reassignComplaint: (id, payload) =>
      request(`/complaints/${id}/assignments/reassign`, { method: 'POST', body: payload }),
    listAssignments: (id) => request(`/complaints/${id}/assignments`),

    // 4.8 AI & Duplicates (ADMIN ONLY)
    getAiPrediction: (id) => request(`/complaints/${id}/ai-prediction`),
    reanalyzeAiPrediction: (id) => request(`/complaints/${id}/ai-prediction/reanalyze`, { method: 'POST' }),
    reviewAiPrediction: (id, payload) =>
      request(`/complaints/${id}/ai-prediction/review`, { method: 'PUT', body: payload }),
    listDuplicates: (id) => request(`/complaints/${id}/duplicates`),
    reviewDuplicate: (id, linkId, decision) =>
      request(`/complaints/${id}/duplicates/${linkId}/review`, { method: 'PUT', body: { decision } }),

    // 4.9 Resolution Evidence, Feedback, Reopen
    uploadEvidence: (id, file, description) => {
      const fd = new FormData();
      fd.append('file', file);
      return request(`/complaints/${id}/evidence`, {
        method: 'POST',
        params: description ? { description } : {},
        body: fd,
        isMultipart: true
      });
    },
    listEvidence: (id) => request(`/complaints/${id}/evidence`),
    reviewEvidence: (id, evidenceId, payload) =>
      request(`/complaints/${id}/evidence/${evidenceId}/review`, { method: 'PUT', body: payload }),
    submitFeedback: (id, payload) => request(`/complaints/${id}/feedback`, { method: 'POST', body: payload }),
    getFeedback: (id) => request(`/complaints/${id}/feedback`),
    reopenComplaint: (id, reason) =>
      request(`/complaints/${id}/reopen`, { method: 'POST', body: { reason } }),

    // 4.10 Locations (ADMIN & OFFICER ONLY)
    getLocationMarkers: (params) => request('/locations/complaints', { params }),
    getLocationHotspots: (params) => request('/locations/hotspots', { params }),

    // 4.11 Analytics (ADMIN & OFFICER ONLY)
    getAnalyticsSummary: (params) => request('/analytics/summary', { params }),
    getAnalyticsByCategory: (params) => request('/analytics/by-category', { params }),
    getAnalyticsByDepartment: (params) => request('/analytics/by-department', { params }),
    getAnalyticsByPriority: (params) => request('/analytics/by-priority', { params }),
    getAnalyticsResolutionTime: (params) => request('/analytics/resolution-time', { params }),
    getAnalyticsTrends: (params) => request('/analytics/trends', { params }),
    getAnalyticsGeoDistribution: (params) => request('/analytics/geo-distribution', { params })
  };
}

// --- AUTH & APP CONTEXT ---

const AuthContext = createContext(null);

function useAuth() {
  return useContext(AuthContext);
}

// --- AUTHENTICATED IMAGE COMPONENT (Fetches protected binary endpoints with Bearer token) ---

function ProtectedImage({ downloadUrl, alt, className = 'w-full h-40 object-cover rounded-xl' }) {
  const { api } = useAuth();
  const [objectUrl, setObjectUrl] = useState(null);
  const [loading, setLoading] = useState(true);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    let active = true;
    let createdUrl = null;
    setLoading(true);
    setFailed(false);

    api
      .fetchAuthenticatedBlob(downloadUrl)
      .then((blob) => {
        if (!active) return;
        createdUrl = URL.createObjectURL(blob);
        setObjectUrl(createdUrl);
        setLoading(false);
      })
      .catch(() => {
        if (!active) return;
        setFailed(true);
        setLoading(false);
      });

    return () => {
      active = false;
      if (createdUrl) URL.revokeObjectURL(createdUrl);
    };
  }, [api, downloadUrl]);

  if (loading) {
    return (
      <div className={`${className} bg-stone-100 animate-pulse flex items-center justify-center text-xs text-stone-400`}>
        Loading image...
      </div>
    );
  }
  if (failed || !objectUrl) {
    return (
      <div className={`${className} bg-stone-100 border border-stone-200 flex flex-col items-center justify-center text-xs text-stone-500 p-3`}>
        <Camera className="w-5 h-5 mb-1 text-stone-400" />
        <span>Preview unavailable</span>
      </div>
    );
  }
  return <img src={objectUrl} alt={alt} className={className} />;
}

// --- INTERACTIVE COORDINATE PICKER & MAP VIEWER ---
// Uses real OpenStreetMap tiles (tile.openstreetmap.org) with interactive pan/click coordinate selection
// and marker plotting so users get full map interactivity with zero external CDN failures.

function InteractiveCoordinateMap({
  latitude,
  longitude,
  onSelectCoords,
  markers = [],
  hotspots = [],
  onSelectMarker,
  readOnly = false,
  heightClass = 'h-72'
}) {
  const lat = Number.isFinite(Number(latitude)) ? Number(latitude) : 12.3051;
  const lng = Number.isFinite(Number(longitude)) ? Number(longitude) : 76.6551;
  const [zoom, setZoom] = useState(14);
  const [center, setCenter] = useState({ lat, lng });
  const [size, setSize] = useState({ width: 800, height: 400 });
  const [isDragging, setIsDragging] = useState(false);
  const containerRef = useRef(null);
  const dragRef = useRef({ active: false, startX: 0, startY: 0, startWorldX: 0, startWorldY: 0, moved: false });
  const suppressClickRef = useRef(false);

  useEffect(() => {
    if (Number.isFinite(Number(latitude)) && Number.isFinite(Number(longitude))) {
      setCenter({ lat: Number(latitude), lng: Number(longitude) });
    }
  }, [latitude, longitude]);

  useEffect(() => {
    const el = containerRef.current;
    if (!el) return;
    const updateSize = () => {
      const rect = el.getBoundingClientRect();
      if (rect.width > 0 && rect.height > 0) {
        setSize({ width: rect.width, height: rect.height });
      }
    };
    updateSize();
    if (typeof ResizeObserver === 'undefined') return;
    const observer = new ResizeObserver(updateSize);
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  const projectWorld = useCallback((targetLat, targetLng, z) => {
    const scale = 256 * Math.pow(2, z);
    const clampedLat = Math.max(-85.0511, Math.min(85.0511, targetLat));
    const x = ((targetLng + 180) / 360) * scale;
    const sinLat = Math.sin((clampedLat * Math.PI) / 180);
    const y = (0.5 - Math.log((1 + sinLat) / (1 - sinLat)) / (4 * Math.PI)) * scale;
    return { x, y };
  }, []);

  const unprojectWorld = useCallback((worldX, worldY, z) => {
    const scale = 256 * Math.pow(2, z);
    const wrappedLng = ((((worldX / scale) * 360 - 180) + 540) % 360) - 180;
    const n = Math.PI - (2 * Math.PI * worldY) / scale;
    const newLat = (180 / Math.PI) * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n)));
    return {
      lat: Number(Math.max(-85, Math.min(85, newLat)).toFixed(6)),
      lng: Number(Math.max(-180, Math.min(180, wrappedLng)).toFixed(6))
    };
  }, []);

  // Web Mercator projection helpers for OSM slippy tiles
  const latLngToPixel = useCallback(
    (targetLat, targetLng, width, height) => {
      const c = projectWorld(center.lat, center.lng, zoom);
      const p = projectWorld(targetLat, targetLng, zoom);
      return {
        x: width / 2 + (p.x - c.x),
        y: height / 2 + (p.y - c.y)
      };
    },
    [center, zoom, projectWorld]
  );

  const pixelToLatLng = useCallback(
    (px, py, width, height) => {
      const c = projectWorld(center.lat, center.lng, zoom);
      return unprojectWorld(c.x + (px - width / 2), c.y + (py - height / 2), zoom);
    },
    [center, zoom, projectWorld, unprojectWorld]
  );

  // Compute visible OSM tile grid around center at native 256x256px
  const tiles = useMemo(() => {
    const n = Math.pow(2, zoom);
    const centerTileX = Math.floor(((center.lng + 180) / 360) * n);
    const latRad = (center.lat * Math.PI) / 180;
    const centerTileY = Math.floor(((1 - Math.log(Math.tan(latRad) + 1 / Math.cos(latRad)) / Math.PI) / 2) * n);

    const tileTopLeftLng = (centerTileX / n) * 360 - 180;
    const tileTopLeftLatRad = Math.atan(Math.sinh(Math.PI * (1 - (2 * centerTileY) / n)));
    const tileTopLeftLat = (tileTopLeftLatRad * 180) / Math.PI;

    const offset = latLngToPixel(tileTopLeftLat, tileTopLeftLng, size.width, size.height);
    const halfCols = Math.ceil(size.width / 256 / 2) + 1;
    const halfRows = Math.ceil(size.height / 256 / 2) + 1;
    const list = [];
    for (let dx = -halfCols; dx <= halfCols; dx++) {
      for (let dy = -halfRows; dy <= halfRows; dy++) {
        const tx = (((centerTileX + dx) % n) + n) % n;
        const ty = centerTileY + dy;
        if (ty >= 0 && ty < n) {
          list.push({
            key: `${zoom}-${tx}-${ty}`,
            url: `https://tile.openstreetmap.org/${zoom}/${tx}/${ty}.png`,
            left: offset.x + dx * 256,
            top: offset.y + dy * 256
          });
        }
      }
    }
    return list;
  }, [center, zoom, size.width, size.height, latLngToPixel]);

  const handlePointerDown = (e) => {
    if (e.button !== 0) return;
    if (e.target.closest('button')) return;
    const worldCenter = projectWorld(center.lat, center.lng, zoom);
    dragRef.current = {
      active: true,
      startX: e.clientX,
      startY: e.clientY,
      startWorldX: worldCenter.x,
      startWorldY: worldCenter.y,
      moved: false
    };
    suppressClickRef.current = false;
    setIsDragging(true);
    e.currentTarget.setPointerCapture?.(e.pointerId);
  };

  const handlePointerMove = (e) => {
    if (!dragRef.current.active) return;
    const dx = e.clientX - dragRef.current.startX;
    const dy = e.clientY - dragRef.current.startY;
    if (!dragRef.current.moved && Math.hypot(dx, dy) > 5) {
      dragRef.current.moved = true;
      suppressClickRef.current = true;
    }
    if (dragRef.current.moved) {
      const next = unprojectWorld(dragRef.current.startWorldX - dx, dragRef.current.startWorldY - dy, zoom);
      setCenter(next);
    }
  };

  const handlePointerUp = (e) => {
    if (!dragRef.current.active) return;
    dragRef.current.active = false;
    setIsDragging(false);
    e.currentTarget.releasePointerCapture?.(e.pointerId);
  };

  const handleCanvasClick = (e) => {
    if (suppressClickRef.current) {
      suppressClickRef.current = false;
      return;
    }
    if (readOnly || !onSelectCoords) return;
    const rect = e.currentTarget.getBoundingClientRect();
    const px = e.clientX - rect.left;
    const py = e.clientY - rect.top;
    const coords = pixelToLatLng(px, py, rect.width, rect.height);
    onSelectCoords(coords.lat, coords.lng);
  };

  const selectedPos = latLngToPixel(lat, lng, size.width, size.height);

  return (
    <div
      ref={containerRef}
      className={`relative w-full ${heightClass} rounded-2xl overflow-hidden border border-stone-200 bg-stone-100 select-none`}
    >
      <div
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerUp}
        onPointerCancel={handlePointerUp}
        onClick={handleCanvasClick}
        className={`relative w-full h-full touch-none ${
          isDragging ? 'cursor-grabbing' : readOnly ? 'cursor-grab' : 'cursor-crosshair'
        }`}
      >
        {/* OSM Tile Layer */}
        <div className="absolute inset-0 pointer-events-none">
          {tiles.map((t) => (
            <img
              key={t.key}
              src={t.url}
              alt=""
              style={{
                position: 'absolute',
                left: `${t.left}px`,
                top: `${t.top}px`,
                width: '256px',
                height: '256px'
              }}
              className="max-w-none opacity-95"
            />
          ))}
        </div>

        {/* Hotspot Density Cells (Officer/Admin Map) */}
        {hotspots.map((h, idx) => {
          const pos = latLngToPixel(h.centerLatitude, h.centerLongitude, size.width, size.height);
          if (pos.x < -64 || pos.x > size.width + 64 || pos.y < -64 || pos.y > size.height + 64) return null;
          return (
            <div
              key={`hotspot-${h.cellLatIndex}-${h.cellLngIndex}-${idx}`}
              style={{ left: `${pos.x}px`, top: `${pos.y}px` }}
              className="absolute -translate-x-1/2 -translate-y-1/2 pointer-events-none"
            >
              <div className="w-16 h-16 rounded-full bg-teal-500/25 border border-teal-600/40 flex items-center justify-center">
                <span className="text-[11px] font-bold text-teal-900 bg-white/90 px-1.5 py-0.5 rounded-full shadow-sm">
                  {h.count}
                </span>
              </div>
            </div>
          );
        })}

        {/* Multi-Marker Overlay (Officer/Admin Spatial Map) */}
        {markers.map((m) => {
          const pos = latLngToPixel(m.latitude, m.longitude, size.width, size.height);
          if (pos.x < -24 || pos.x > size.width + 24 || pos.y < -24 || pos.y > size.height + 24) return null;
          const cat = getCategoryMeta(m.category);
          return (
            <button
              key={m.id}
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                onSelectMarker && onSelectMarker(m);
              }}
              style={{ left: `${pos.x}px`, top: `${pos.y}px` }}
              title={`${m.complaintNumber}: ${m.title}`}
              className="absolute -translate-x-1/2 -translate-y-1/2 z-10 group focus:outline-none"
            >
              <span
                style={{ backgroundColor: cat.color }}
                className="flex items-center justify-center w-7 h-7 rounded-full text-white shadow-md border-2 border-white group-hover:scale-125 transition-transform"
              >
                <MapPin className="w-3.5 h-3.5" />
              </span>
            </button>
          );
        })}

        {/* Single Selected Coordinate Pin (Citizen Report / Complaint Detail) */}
        {markers.length === 0 && (
          <div
            style={{
              left: `${selectedPos.x}px`,
              top: `${selectedPos.y}px`
            }}
            className="absolute -translate-x-1/2 -translate-y-full pointer-events-none z-10"
          >
            <div className="bg-teal-700 text-white p-2 rounded-full shadow-lg border-2 border-white">
              <MapPin className="w-4 h-4" />
            </div>
          </div>
        )}
      </div>

      {/* Zoom & Recenter Controls */}
      <div className="absolute top-3 right-3 z-20 flex flex-col bg-white/95 backdrop-blur border border-stone-200 rounded-xl shadow-sm overflow-hidden">
        <button
          type="button"
          onClick={() => setZoom((z) => Math.min(18, z + 1))}
          className="px-2.5 py-1.5 text-sm font-bold text-stone-700 hover:bg-stone-100 border-b border-stone-200"
          title="Zoom in"
        >
          +
        </button>
        <button
          type="button"
          onClick={() => setZoom((z) => Math.max(10, z - 1))}
          className="px-2.5 py-1.5 text-sm font-bold text-stone-700 hover:bg-stone-100 border-b border-stone-200"
          title="Zoom out"
        >
          −
        </button>
        <button
          type="button"
          onClick={() => setCenter({ lat, lng })}
          className="px-2 py-1.5 text-[11px] font-semibold text-stone-700 hover:bg-stone-100"
          title="Recenter map"
        >
          ⌖
        </button>
      </div>

      {/* Coordinate Pill & Attribution */}
      <div className="absolute bottom-2 left-2 right-2 z-20 flex items-center justify-between pointer-events-none text-[11px]">
        <span className="bg-white/95 backdrop-blur px-2.5 py-1 rounded-lg border border-stone-200 text-stone-700 font-mono shadow-sm">
          {lat.toFixed(5)}, {lng.toFixed(5)} · {readOnly ? 'Drag to pan' : 'Drag to pan, click to pin'}
        </span>
        <span className="bg-white/90 px-2 py-0.5 rounded text-stone-500">
          © OpenStreetMap contributors
        </span>
      </div>
    </div>
  );
}

// --- REUSABLE UI FEEDBACK COMPONENTS ---

function AlertBanner({ type = 'error', message, onClose }) {
  if (!message) return null;
  const styles =
    type === 'success'
      ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
      : type === 'info'
      ? 'bg-sky-50 border-sky-200 text-sky-900'
      : 'bg-rose-50 border-rose-200 text-rose-900';

  return (
    <div className={`flex items-start justify-between gap-3 p-4 rounded-xl border ${styles} animate-fadeIn`}>
      <div className="flex items-start gap-2.5 text-sm">
        {type === 'success' ? (
          <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
        ) : type === 'info' ? (
          <Info className="w-5 h-5 text-sky-600 shrink-0 mt-0.5" />
        ) : (
          <AlertCircle className="w-5 h-5 text-rose-600 shrink-0 mt-0.5" />
        )}
        <span>{message}</span>
      </div>
      {onClose && (
        <button type="button" onClick={onClose} className="text-stone-400 hover:text-stone-700">
          <X className="w-4 h-4" />
        </button>
      )}
    </div>
  );
}

function PaginationBar({ pageData, onPageChange }) {
  if (!pageData || pageData.totalPages <= 1) return null;
  return (
    <div className="flex flex-wrap items-center justify-between gap-3 pt-4 border-t border-stone-200 text-sm text-stone-600">
      <span>
        Page <strong className="text-stone-900">{pageData.page + 1}</strong> of{' '}
        <strong className="text-stone-900">{pageData.totalPages}</strong> ({pageData.totalElements} total records)
      </span>
      <div className="flex items-center gap-2">
        <button
          type="button"
          disabled={pageData.first}
          onClick={() => onPageChange(pageData.page - 1)}
          className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-stone-300 bg-white text-stone-700 hover:bg-stone-50 disabled:opacity-40 disabled:pointer-events-none"
        >
          <ChevronLeft className="w-4 h-4" /> Previous
        </button>
        <button
          type="button"
          disabled={pageData.last}
          onClick={() => onPageChange(pageData.page + 1)}
          className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-stone-300 bg-white text-stone-700 hover:bg-stone-50 disabled:opacity-40 disabled:pointer-events-none"
        >
          Next <ChevronRight className="w-4 h-4" />
        </button>
      </div>
    </div>
  );
}

// --- PAGE 1: AUTHENTICATION (LOGIN & CITIZEN SELF-REGISTRATION) ---

function AuthPortal() {
  const { api, completeAuth, apiBaseUrl, setApiBaseUrl } = useAuth();
  const [mode, setMode] = useState('login'); // 'login' | 'register'
  const [showServerConfig, setShowServerConfig] = useState(false);

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState([]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    setFieldErrors([]);

    try {
      const authRes =
        mode === 'login'
          ? await api.login({ email: email.trim(), password })
          : await api.register({
              email: email.trim(),
              password,
              fullName: fullName.trim(),
              ...(phone.trim() ? { phone: phone.trim() } : {})
            });
      completeAuth(authRes);
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors || []);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#f7f6f2] text-stone-800 flex flex-col justify-between">
      {/* Top Civic Header */}
      <header className="bg-white border-b border-stone-200/80">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-teal-700 text-white flex items-center justify-center shadow-sm">
              <Building2 className="w-5 h-5" />
            </div>
            <div>
              <span className="font-bold text-lg text-stone-900 tracking-tight">CivicPulse</span>
              <span className="ml-2 text-xs font-medium px-2 py-0.5 rounded-full bg-teal-50 text-teal-800 border border-teal-200">
                Municipal Services
              </span>
            </div>
          </div>

          <button
            type="button"
            onClick={() => setShowServerConfig(!showServerConfig)}
            className="text-xs font-medium text-stone-600 hover:text-teal-700 inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-stone-200 bg-stone-50"
          >
            <SlidersHorizontal className="w-3.5 h-3.5" />
            API Endpoint
          </button>
        </div>
      </header>

      <main className="max-w-6xl w-full mx-auto px-4 sm:px-6 py-10 grid grid-cols-1 lg:grid-cols-12 gap-10 items-center">
        {/* Left Welcoming Civic Info */}
        <div className="lg:col-span-6 space-y-6">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-teal-50 border border-teal-200 text-teal-800 text-xs font-semibold">
            <ShieldCheck className="w-4 h-4" /> Official Resident & Department Portal
          </div>
          <h1 className="text-3xl sm:text-4xl font-bold text-stone-900 leading-tight">
            Report neighborhood issues and track municipal resolution transparently.
          </h1>
          <p className="text-base text-stone-600 leading-relaxed">
            CivicPulse connects residents directly with city engineering, sanitation, water supply, and street lighting teams—with AI-assisted triage and verified photo resolution proof.
          </p>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2">
            <div className="bg-white p-4 rounded-2xl border border-stone-200/90 shadow-sm">
              <div className="w-9 h-9 rounded-lg bg-sky-50 text-sky-700 flex items-center justify-center mb-2.5">
                <MapPin className="w-5 h-5" />
              </div>
              <h3 className="font-semibold text-stone-900 text-sm">Pinpoint Location & Photos</h3>
              <p className="text-xs text-stone-500 mt-1">
                Drop an exact map pin and upload field photos so repair crews arrive prepared.
              </p>
            </div>
            <div className="bg-white p-4 rounded-2xl border border-stone-200/90 shadow-sm">
              <div className="w-9 h-9 rounded-lg bg-emerald-50 text-emerald-700 flex items-center justify-center mb-2.5">
                <CheckCircle2 className="w-5 h-5" />
              </div>
              <h3 className="font-semibold text-stone-900 text-sm">Verified Resolution & Feedback</h3>
              <p className="text-xs text-stone-500 mt-1">
                Inspect approved completion photos, rate service quality, or reopen unresolved tickets.
              </p>
            </div>
          </div>
        </div>

        {/* Right Sign-In / Citizen Register Card */}
        <div className="lg:col-span-6">
          <div className="bg-white rounded-3xl border border-stone-200 shadow-sm p-6 sm:p-8 max-w-md mx-auto">
            {showServerConfig && (
              <div className="mb-5 p-3.5 rounded-xl bg-stone-50 border border-stone-200 space-y-2">
                <label className="block text-xs font-semibold text-stone-700">Spring Boot Backend URL</label>
                <input
                  type="text"
                  value={apiBaseUrl}
                  onChange={(e) => setApiBaseUrl(e.target.value)}
                  className="w-full px-3 py-1.5 text-xs font-mono bg-white border border-stone-300 rounded-lg focus:outline-none focus:border-teal-600"
                />
              </div>
            )}

            {/* Mode Switcher Tabs */}
            <div className="grid grid-cols-2 gap-1 p-1 bg-stone-100 rounded-xl mb-6">
              <button
                type="button"
                onClick={() => {
                  setMode('login');
                  setError('');
                  setFieldErrors([]);
                }}
                className={`py-2 text-sm font-semibold rounded-lg transition-all ${
                  mode === 'login' ? 'bg-white text-stone-900 shadow-sm' : 'text-stone-600 hover:text-stone-900'
                }`}
              >
                Sign In
              </button>
              <button
                type="button"
                onClick={() => {
                  setMode('register');
                  setError('');
                  setFieldErrors([]);
                }}
                className={`py-2 text-sm font-semibold rounded-lg transition-all ${
                  mode === 'register' ? 'bg-white text-stone-900 shadow-sm' : 'text-stone-600 hover:text-stone-900'
                }`}
              >
                Citizen Sign Up
              </button>
            </div>

            {error && (
              <div className="mb-4">
                <AlertBanner type="error" message={error} onClose={() => setError('')} />
                {fieldErrors.length > 0 && (
                  <ul className="mt-2 text-xs text-rose-700 list-disc pl-5 space-y-0.5">
                    {fieldErrors.map((fe, idx) => (
                      <li key={idx}>
                        <strong>{fe.field}:</strong> {fe.message}
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-4">
              {mode === 'register' && (
                <>
                  <div>
                    <label className="block text-xs font-semibold text-stone-700 mb-1">Full Name *</label>
                    <input
                      type="text"
                      required
                      maxLength={150}
                      value={fullName}
                      onChange={(e) => setFullName(e.target.value)}
                      placeholder="e.g., Ananya Rao"
                      className="w-full px-3.5 py-2.5 rounded-xl border border-stone-300 text-sm focus:outline-none focus:border-teal-600"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-stone-700 mb-1">
                      Phone Number (Optional)
                    </label>
                    <input
                      type="tel"
                      value={phone}
                      onChange={(e) => setPhone(e.target.value)}
                      placeholder="+91 98765 43210"
                      className="w-full px-3.5 py-2.5 rounded-xl border border-stone-300 text-sm focus:outline-none focus:border-teal-600"
                    />
                  </div>
                </>
              )}

              <div>
                <label className="block text-xs font-semibold text-stone-700 mb-1">Email Address *</label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="resident@example.com"
                  className="w-full px-3.5 py-2.5 rounded-xl border border-stone-300 text-sm focus:outline-none focus:border-teal-600"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-stone-700 mb-1">
                  Password * {mode === 'register' && <span className="font-normal text-stone-500">(8–72 chars)</span>}
                </label>
                <input
                  type="password"
                  required
                  minLength={mode === 'register' ? 8 : 1}
                  maxLength={72}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  className="w-full px-3.5 py-2.5 rounded-xl border border-stone-300 text-sm focus:outline-none focus:border-teal-600"
                />
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="w-full py-3 rounded-xl bg-teal-700 hover:bg-teal-800 disabled:opacity-50 text-white font-semibold text-sm flex items-center justify-center gap-2 transition-colors shadow-sm"
              >
                {mode === 'login' ? <LogIn className="w-4 h-4" /> : <UserPlus className="w-4 h-4" />}
                <span>
                  {submitting
                    ? 'Please wait...'
                    : mode === 'login'
                    ? 'Sign In to Portal'
                    : 'Create Resident Account'}
                </span>
              </button>
            </form>

            {mode === 'register' && (
              <p className="text-xs text-stone-500 text-center mt-4">
                Self-registration creates a <strong>Citizen</strong> account. Department Officers and Admins are provisioned by your Municipal Administrator.
              </p>
            )}
          </div>
        </div>
      </main>

      <footer className="py-5 text-center text-xs text-stone-500 border-t border-stone-200/80 bg-white">
        CivicPulse Municipal Grievance & Spatial Intelligence Platform
      </footer>
    </div>
  );
}

// --- PAGE 2: CITIZEN — REPORT NEW COMPLAINT (multipart/form-data) ---

function ReportComplaintPage({ onCreated, onCancel }) {
  const { api } = useAuth();

  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState('OTHER');
  const [addressText, setAddressText] = useState('');
  const [latitude, setLatitude] = useState(12.3051);
  const [longitude, setLongitude] = useState(76.6551);
  const [selectedFiles, setSelectedFiles] = useState([]);
  const [locating, setLocating] = useState(false);

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState([]);

  const handleUseBrowserLocation = () => {
    if (!navigator.geolocation) {
      setError('Geolocation is not supported by your browser.');
      return;
    }
    setLocating(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setLatitude(Number(pos.coords.latitude.toFixed(6)));
        setLongitude(Number(pos.coords.longitude.toFixed(6)));
        setLocating(false);
      },
      () => {
        setError('Unable to retrieve GPS coordinates. Please click on the map to pin the location.');
        setLocating(false);
      }
    );
  };

  const handleFileChange = (e) => {
    const files = Array.from(e.target.files || []);
    setSelectedFiles((prev) => [...prev, ...files]);
  };

  const removeFile = (idx) => {
    setSelectedFiles((prev) => prev.filter((_, i) => i !== idx));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    setFieldErrors([]);

    try {
      const payload = {
        title: title.trim(),
        description: description.trim(),
        latitude: Number(latitude),
        longitude: Number(longitude),
        category,
        ...(addressText.trim() ? { addressText: addressText.trim() } : {})
      };
      const created = await api.createComplaint(payload, selectedFiles);
      onCreated(created);
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors || []);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="max-w-5xl mx-auto space-y-6 animate-fadeIn">
      <div className="flex items-center justify-between">
        <div>
          <button
            type="button"
            onClick={onCancel}
            className="inline-flex items-center gap-1.5 text-xs font-semibold text-stone-600 hover:text-teal-700 mb-2"
          >
            <ArrowLeft className="w-3.5 h-3.5" /> Back to My Complaints
          </button>
          <h1 className="text-2xl font-bold text-stone-900">Report a Civic Issue</h1>
          <p className="text-sm text-stone-600 mt-0.5">
            Provide clear details and pin the location on the map. Our AI triage system will analyze urgency and check for nearby duplicates automatically after submission.
          </p>
        </div>
      </div>

      {error && (
        <div>
          <AlertBanner type="error" message={error} onClose={() => setError('')} />
          {fieldErrors.length > 0 && (
            <ul className="mt-2 text-xs text-rose-700 list-disc pl-5">
              {fieldErrors.map((fe, i) => (
                <li key={i}>
                  <strong>{fe.field}:</strong> {fe.message}
                </li>
              ))}
            </ul>
          )}
        </div>
      )}

      <form onSubmit={handleSubmit} className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Left Form Details */}
        <div className="lg:col-span-7 bg-white rounded-2xl border border-stone-200 p-6 space-y-5 shadow-sm">
          <div>
            <label className="block text-xs font-semibold text-stone-700 mb-1.5">
              Issue Title * <span className="font-normal text-stone-500">(max 200 characters)</span>
            </label>
            <input
              type="text"
              required
              maxLength={200}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g., Deep pothole near Sayyaji Rao Road junction"
              className="w-full px-3.5 py-2.5 rounded-xl border border-stone-300 text-sm focus:outline-none focus:border-teal-600"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-stone-700 mb-1.5">Category</label>
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-stone-300 text-sm bg-white focus:outline-none focus:border-teal-600"
              >
                {CATEGORIES.map((c) => (
                  <option key={c.value} value={c.value}>
                    {c.label}
                  </option>
                ))}
              </select>
              <p className="text-[11px] text-stone-500 mt-1">
                Leave as "Other Civic Issue" if unsure—AI classification will suggest a category.
              </p>
            </div>

            <div>
              <label className="block text-xs font-semibold text-stone-700 mb-1.5">
                Street / Landmark Address <span className="font-normal text-stone-500">(optional)</span>
              </label>
              <input
                type="text"
                maxLength={500}
                value={addressText}
                onChange={(e) => setAddressText(e.target.value)}
                placeholder="Near Devaraja Market North Gate"
                className="w-full px-3.5 py-2.5 rounded-xl border border-stone-300 text-sm focus:outline-none focus:border-teal-600"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-stone-700 mb-1.5">
              Detailed Description * <span className="font-normal text-stone-500">(10 to 5000 characters)</span>
            </label>
            <textarea
              rows={5}
              required
              minLength={10}
              maxLength={5000}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Describe what happened, safety hazards, and how long the issue has been present..."
              className="w-full px-3.5 py-2.5 rounded-xl border border-stone-300 text-sm focus:outline-none focus:border-teal-600"
            />
          </div>

          {/* Image Attachments (`images` multipart field) */}
          <div>
            <label className="block text-xs font-semibold text-stone-700 mb-1.5">
              Photo Evidence <span className="font-normal text-stone-500">(JPEG, PNG, or WEBP)</span>
            </label>
            <label className="flex flex-col items-center justify-center p-5 border-2 border-dashed border-stone-300 hover:border-teal-600 rounded-xl bg-stone-50/70 cursor-pointer transition-colors">
              <Camera className="w-6 h-6 text-teal-700 mb-1.5" />
              <span className="text-xs font-semibold text-stone-700">Click to attach photos</span>
              <span className="text-[11px] text-stone-500 mt-0.5">Supports JPEG, PNG, WEBP</span>
              <input
                type="file"
                multiple
                accept="image/jpeg,image/png,image/webp"
                onChange={handleFileChange}
                className="hidden"
              />
            </label>

            {selectedFiles.length > 0 && (
              <div className="mt-3 space-y-2">
                {selectedFiles.map((file, idx) => (
                  <div
                    key={`${file.name}-${idx}`}
                    className="flex items-center justify-between px-3 py-2 bg-stone-50 border border-stone-200 rounded-lg text-xs"
                  >
                    <span className="truncate font-medium text-stone-700">
                      {file.name} <span className="text-stone-400">({formatBytes(file.size)})</span>
                    </span>
                    <button
                      type="button"
                      onClick={() => removeFile(idx)}
                      className="text-rose-600 hover:text-rose-800 ml-2"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="pt-2 flex items-center justify-end gap-3 border-t border-stone-100">
            <button
              type="button"
              onClick={onCancel}
              className="px-4 py-2.5 rounded-xl text-sm font-medium text-stone-600 hover:bg-stone-100"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="px-6 py-2.5 rounded-xl bg-teal-700 hover:bg-teal-800 disabled:opacity-50 text-white text-sm font-semibold inline-flex items-center gap-2 shadow-sm"
            >
              <Send className="w-4 h-4" />
              <span>{submitting ? 'Submitting...' : 'Submit Complaint'}</span>
            </button>
          </div>
        </div>

        {/* Right Location Map Picker */}
        <div className="lg:col-span-5 space-y-4">
          <div className="bg-white rounded-2xl border border-stone-200 p-5 shadow-sm space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-bold text-stone-900 flex items-center gap-1.5">
                <MapPin className="w-4 h-4 text-teal-700" /> Pin Exact Location *
              </h2>
              <button
                type="button"
                onClick={handleUseBrowserLocation}
                disabled={locating}
                className="text-xs font-semibold text-teal-700 hover:text-teal-800 bg-teal-50 px-2.5 py-1 rounded-lg border border-teal-200"
              >
                {locating ? 'Locating...' : 'Use My GPS'}
              </button>
            </div>

            <p className="text-xs text-stone-500">
              Click anywhere on the map to place the pin at the exact problem spot, or enter coordinates below.
            </p>

            <InteractiveCoordinateMap
              latitude={latitude}
              longitude={longitude}
              onSelectCoords={(lat, lng) => {
                setLatitude(lat);
                setLongitude(lng);
              }}
              heightClass="h-64"
            />

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-[11px] font-semibold text-stone-600 mb-1">Latitude (-90 to 90)</label>
                <input
                  type="number"
                  step="any"
                  required
                  min={-90}
                  max={90}
                  value={latitude}
                  onChange={(e) => setLatitude(e.target.value)}
                  className="w-full px-3 py-2 rounded-lg border border-stone-300 text-xs font-mono"
                />
              </div>
              <div>
                <label className="block text-[11px] font-semibold text-stone-600 mb-1">Longitude (-180 to 180)</label>
                <input
                  type="number"
                  step="any"
                  required
                  min={-180}
                  max={180}
                  value={longitude}
                  onChange={(e) => setLongitude(e.target.value)}
                  className="w-full px-3 py-2 rounded-lg border border-stone-300 text-xs font-mono"
                />
              </div>
            </div>
          </div>
        </div>
      </form>
    </div>
  );
}

// --- PAGE 3: COMPLAINT LIST (CITIZEN `/complaints/me` vs OFFICER/ADMIN `/complaints`) ---

function ComplaintListPage({ onOpenComplaint, onNavigateReport }) {
  const { api, user } = useAuth();
  const isCitizen = user.role === 'CITIZEN';
  const isAdmin = user.role === 'ADMIN';

  const [pageData, setPageData] = useState(null);
  const [departments, setDepartments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Query parameters matching ComplaintSearchRequest
  const [page, setPage] = useState(0);
  const [size] = useState(10);
  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');
  const [priorityFilter, setPriorityFilter] = useState('');
  const [departmentFilter, setDepartmentFilter] = useState('');
  const [sortBy, setSortBy] = useState('createdAt');
  const [direction, setDirection] = useState('desc');

  useEffect(() => {
    if (isAdmin) {
      api.listDepartments(false).then(setDepartments).catch(() => {});
    }
  }, [api, isAdmin]);

  const fetchComplaints = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = {
        page,
        size,
        sortBy,
        direction,
        ...(keyword.trim() ? { keyword: keyword.trim() } : {}),
        ...(statusFilter ? { status: [statusFilter] } : {}),
        ...(categoryFilter ? { category: [categoryFilter] } : {}),
        ...(priorityFilter ? { priority: [priorityFilter] } : {}),
        ...(isAdmin && departmentFilter ? { departmentId: departmentFilter } : {})
      };
      const res = isCitizen ? await api.listMyComplaints(params) : await api.listComplaints(params);
      setPageData(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, [api, isCitizen, isAdmin, page, size, sortBy, direction, keyword, statusFilter, categoryFilter, priorityFilter, departmentFilter]);

  useEffect(() => {
    fetchComplaints();
  }, [fetchComplaints]);

  const handleResetFilters = () => {
    setKeyword('');
    setStatusFilter('');
    setCategoryFilter('');
    setPriorityFilter('');
    setDepartmentFilter('');
    setPage(0);
  };

  return (
    <div className="space-y-6 animate-fadeIn">
      {/* Page Header */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-stone-900">
            {isCitizen
              ? 'My Civic Complaints'
              : user.role === 'DEPARTMENT_OFFICER'
              ? 'Department Assigned Queue'
              : 'All Municipal Complaints'}
          </h1>
          <p className="text-sm text-stone-600 mt-0.5">
            {isCitizen
              ? 'Track live progress, inspect resolution photos, and share service feedback.'
              : user.role === 'DEPARTMENT_OFFICER'
              ? 'Showing complaints scoped exclusively to your assigned department.'
              : 'System-wide complaint registry, assignment, and triage oversight.'}
          </p>
        </div>

        {isCitizen && (
          <button
            type="button"
            onClick={onNavigateReport}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-teal-700 hover:bg-teal-800 text-white text-sm font-semibold shadow-sm transition-colors"
          >
            <PlusCircle className="w-4 h-4" /> Report New Issue
          </button>
        )}
      </div>

      {/* Filter Bar */}
      <div className="bg-white rounded-2xl border border-stone-200 p-4 shadow-sm space-y-3">
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
          <div className="relative lg:col-span-2">
            <Search className="w-4 h-4 text-stone-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={keyword}
              onChange={(e) => {
                setKeyword(e.target.value);
                setPage(0);
              }}
              placeholder="Search complaint number, title, or description..."
              className="w-full pl-9 pr-3 py-2 rounded-xl border border-stone-300 text-sm focus:outline-none focus:border-teal-600"
            />
          </div>

          <select
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value);
              setPage(0);
            }}
            className="px-3 py-2 rounded-xl border border-stone-300 text-sm bg-white focus:outline-none focus:border-teal-600"
          >
            <option value="">All Statuses</option>
            {ALL_STATUSES.map((st) => (
              <option key={st} value={st}>
                {STATUS_META[st].label}
              </option>
            ))}
          </select>

          <select
            value={categoryFilter}
            onChange={(e) => {
              setCategoryFilter(e.target.value);
              setPage(0);
            }}
            className="px-3 py-2 rounded-xl border border-stone-300 text-sm bg-white focus:outline-none focus:border-teal-600"
          >
            <option value="">All Categories</option>
            {CATEGORIES.map((c) => (
              <option key={c.value} value={c.value}>
                {c.label}
              </option>
            ))}
          </select>

          <select
            value={priorityFilter}
            onChange={(e) => {
              setPriorityFilter(e.target.value);
              setPage(0);
            }}
            className="px-3 py-2 rounded-xl border border-stone-300 text-sm bg-white focus:outline-none focus:border-teal-600"
          >
            <option value="">All Priorities</option>
            {PRIORITIES.map((p) => (
              <option key={p.value} value={p.value}>
                {p.label}
              </option>
            ))}
          </select>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-3 pt-2 border-t border-stone-100 text-xs">
          <div className="flex flex-wrap items-center gap-2">
            {isAdmin && (
              <select
                value={departmentFilter}
                onChange={(e) => {
                  setDepartmentFilter(e.target.value);
                  setPage(0);
                }}
                className="px-2.5 py-1.5 rounded-lg border border-stone-300 bg-white text-stone-700"
              >
                <option value="">All Departments</option>
                {departments.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name} ({d.code})
                  </option>
                ))}
              </select>
            )}

            <span className="text-stone-500">Sort by:</span>
            <select
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value)}
              className="px-2.5 py-1.5 rounded-lg border border-stone-300 bg-white text-stone-700"
            >
              <option value="createdAt">Created Date</option>
              <option value="updatedAt">Last Updated</option>
              <option value="priority">Priority</option>
              <option value="status">Status</option>
              <option value="title">Title</option>
            </select>
            <button
              type="button"
              onClick={() => setDirection((d) => (d === 'desc' ? 'asc' : 'desc'))}
              className="px-2.5 py-1.5 rounded-lg border border-stone-300 bg-stone-50 text-stone-700 hover:bg-stone-100 font-medium"
            >
              {direction === 'desc' ? 'Newest / Highest First' : 'Oldest / Lowest First'}
            </button>
          </div>

          {(keyword || statusFilter || categoryFilter || priorityFilter || departmentFilter) && (
            <button
              type="button"
              onClick={handleResetFilters}
              className="text-teal-700 hover:text-teal-900 font-semibold"
            >
              Clear all filters
            </button>
          )}
        </div>
      </div>

      {error && <AlertBanner type="error" message={error} onClose={() => setError('')} />}

      {/* Results Area */}
      {loading ? (
        <div className="space-y-3">
          {[1, 2, 3].map((n) => (
            <div key={n} className="h-28 bg-white rounded-2xl border border-stone-200 animate-pulse" />
          ))}
        </div>
      ) : !pageData || pageData.content.length === 0 ? (
        <div className="bg-white rounded-2xl border border-stone-200 p-12 text-center space-y-3">
          <div className="w-12 h-12 rounded-2xl bg-stone-100 text-stone-500 flex items-center justify-center mx-auto">
            <FileText className="w-6 h-6" />
          </div>
          <h3 className="text-base font-bold text-stone-900">No complaints found</h3>
          <p className="text-sm text-stone-500 max-w-md mx-auto">
            {isCitizen
              ? 'You have not submitted any complaints matching these filters yet.'
              : 'No complaints match your department scope and active filter selection.'}
          </p>
          {isCitizen && (
            <button
              type="button"
              onClick={onNavigateReport}
              className="mt-2 inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-teal-700 text-white text-sm font-semibold"
            >
              <PlusCircle className="w-4 h-4" /> Submit Your First Report
            </button>
          )}
        </div>
      ) : (
        <div className="space-y-3">
          {pageData.content.map((item) => {
            const cat = getCategoryMeta(item.category);
            const pri = getPriorityMeta(item.priority);
            const st = getStatusMeta(item.status);
            return (
              <div
                key={item.id}
                onClick={() => onOpenComplaint(item.id)}
                className="bg-white rounded-2xl border border-stone-200 hover:border-teal-500/60 p-5 shadow-sm hover:shadow transition-all cursor-pointer flex flex-col sm:flex-row sm:items-center justify-between gap-4"
              >
                <div className="space-y-2 min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-xs font-mono font-bold text-teal-800 bg-teal-50 px-2.5 py-0.5 rounded-md border border-teal-200">
                      {item.complaintNumber}
                    </span>
                    <span className={`text-xs font-medium px-2.5 py-0.5 rounded-full border ${cat.badge}`}>
                      {cat.label}
                    </span>
                    <span className={`text-xs font-medium px-2.5 py-0.5 rounded-full border ${pri.badge}`}>
                      {pri.label} Priority
                    </span>
                  </div>

                  <h3 className="text-base font-bold text-stone-900 truncate">{item.title}</h3>

                  <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-stone-500">
                    <span className="inline-flex items-center gap-1">
                      <Clock className="w-3.5 h-3.5" /> {formatDateTime(item.createdAt)}
                    </span>
                    {item.department && (
                      <span className="inline-flex items-center gap-1 text-stone-700 font-medium">
                        <Building2 className="w-3.5 h-3.5 text-teal-700" /> {item.department.name}
                      </span>
                    )}
                    {item.officer && (
                      <span className="inline-flex items-center gap-1">
                        <User className="w-3.5 h-3.5" /> Officer: {item.officer.fullName}
                      </span>
                    )}
                  </div>
                </div>

                <div className="flex items-center justify-between sm:justify-end gap-3 shrink-0">
                  <span className={`inline-flex items-center gap-1.5 text-xs font-semibold px-3 py-1 rounded-full border ${st.badge}`}>
                    <span className={`w-2 h-2 rounded-full ${st.dot}`} />
                    {st.label}
                  </span>
                  <ChevronRight className="w-5 h-5 text-stone-400" />
                </div>
              </div>
            );
          })}

          <PaginationBar pageData={pageData} onPageChange={setPage} />
        </div>
      )}
    </div>
  );
}

// --- PAGE 4: COMPLAINT DETAIL & FULL LIFECYCLE WORKSPACE ---

function ComplaintDetailPage({ complaintId, onBack, onOpenComplaint }) {
  const { api, user } = useAuth();
  const isCitizen = user.role === 'CITIZEN';
  const isOfficer = user.role === 'DEPARTMENT_OFFICER';
  const isAdmin = user.role === 'ADMIN';

  const [complaint, setComplaint] = useState(null);
  const [history, setHistory] = useState([]);
  const [evidence, setEvidence] = useState([]);
  const [feedback, setFeedback] = useState(null);
  const [assignments, setAssignments] = useState([]);

  // Admin-only AI & Duplicate state
  const [aiPrediction, setAiPrediction] = useState(null);
  const [aiLoading, setAiLoading] = useState(false);
  const [duplicates, setDuplicates] = useState([]);

  // Admin reference data for assignment/review
  const [departments, setDepartments] = useState([]);
  const [deptOfficers, setDeptOfficers] = useState([]);

  const [loading, setLoading] = useState(true);
  const [banner, setBanner] = useState(null); // { type, message }

  // Interactive Modal / Inline Forms State
  const [isEditing, setIsEditing] = useState(false);
  const [editForm, setEditForm] = useState({ title: '', description: '', addressText: '', category: 'OTHER', latitude: 0, longitude: 0 });

  const [withdrawReason, setWithdrawReason] = useState('');
  const [showWithdrawBox, setShowWithdrawBox] = useState(false);

  const [reopenReason, setReopenReason] = useState('');
  const [showReopenBox, setShowReopenBox] = useState(false);

  const [statusTarget, setStatusTarget] = useState('');
  const [statusRemarks, setStatusRemarks] = useState('');

  // Assignment form (Admin)
  const [assignDeptId, setAssignDeptId] = useState('');
  const [assignOfficerId, setAssignOfficerId] = useState('');
  const [assignRemarks, setAssignRemarks] = useState('');

  // Manual Classification Override (Admin)
  const [classCategory, setClassCategory] = useState('');
  const [classPriority, setClassPriority] = useState('');

  // Evidence Upload (Staff)
  const [evidenceFile, setEvidenceFile] = useState(null);
  const [evidenceDesc, setEvidenceDesc] = useState('');
  const [evidenceFileKey, setEvidenceFileKey] = useState(0);

  // Citizen Add Attachments (`SUBMITTED`, `UNDER_REVIEW`, `REOPENED`)
  const [moreFiles, setMoreFiles] = useState([]);
  const [moreFilesKey, setMoreFilesKey] = useState(0);

  // Feedback Form (Citizen)
  const [fbRating, setFbRating] = useState(5);
  const [fbComment, setFbComment] = useState('');
  const [fbSatisfied, setFbSatisfied] = useState(true);

  // Admin AI Review form
  const [aiDecision, setAiDecision] = useState('ACCEPT');
  const [aiCorrCategory, setAiCorrCategory] = useState('');
  const [aiCorrPriority, setAiCorrPriority] = useState('');
  const [aiCorrDeptId, setAiCorrDeptId] = useState('');
  const [aiReviewNotes, setAiReviewNotes] = useState('');

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const [cData, hData, evData] = await Promise.all([
        api.getComplaint(complaintId),
        api.getComplaintHistory(complaintId),
        api.listEvidence(complaintId)
      ]);
      setComplaint(cData);
      setHistory(hData || []);
      setEvidence(evData || []);
      setEditForm({
        title: cData.title,
        description: cData.description,
        addressText: cData.addressText || '',
        category: cData.category,
        latitude: cData.latitude,
        longitude: cData.longitude
      });
      setClassCategory(cData.category);
      setClassPriority(cData.priority);

      // Load feedback if exists (404 expected if not submitted yet)
      api
        .getFeedback(complaintId)
        .then((fb) => {
          setFeedback(fb);
          setFbRating(fb.rating);
          setFbComment(fb.comment || '');
          setFbSatisfied(fb.satisfied);
        })
        .catch(() => setFeedback(null));

      // Staff-only assignments list
      if (isAdmin || isOfficer) {
        api.listAssignments(complaintId).then(setAssignments).catch(() => setAssignments([]));
      }

      // Admin-only AI predictions, duplicates, and departments
      if (isAdmin) {
        api.listDepartments(true).then(setDepartments).catch(() => {});
        api
          .getAiPrediction(complaintId)
          .then((pred) => {
            setAiPrediction(pred);
            setAiDecision(pred.status === 'COMPLETED' ? 'ACCEPT' : 'CORRECT');
            setAiCorrCategory(pred.predictedCategory || cData.category);
            setAiCorrPriority(pred.predictedPriority || cData.priority);
            setAiCorrDeptId(pred.recommendedDepartment?.id ? String(pred.recommendedDepartment.id) : '');
          })
          .catch(() => setAiPrediction(null));
        api.listDuplicates(complaintId).then(setDuplicates).catch(() => setDuplicates([]));
      }
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    } finally {
      setLoading(false);
    }
  }, [api, complaintId, isAdmin, isOfficer]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  // Fetch officers whenever Admin selects a department in the assignment box
  useEffect(() => {
    if (isAdmin && assignDeptId) {
      api
        .listDepartmentOfficers(assignDeptId)
        .then((list) => setDeptOfficers((list || []).filter((o) => o.enabled)))
        .catch(() => setDeptOfficers([]));
    } else {
      setDeptOfficers([]);
    }
  }, [api, isAdmin, assignDeptId]);

  if (loading && !complaint) {
    return (
      <div className="max-w-5xl mx-auto space-y-4">
        <div className="h-40 bg-white rounded-2xl border border-stone-200 animate-pulse" />
        <div className="h-64 bg-white rounded-2xl border border-stone-200 animate-pulse" />
      </div>
    );
  }

  if (!complaint) {
    return (
      <div className="max-w-3xl mx-auto space-y-4">
        <AlertBanner type="error" message={banner?.message || 'Complaint could not be loaded.'} />
        <button type="button" onClick={onBack} className="text-sm font-semibold text-teal-700">
          ← Return to list
        </button>
      </div>
    );
  }

  const cat = getCategoryMeta(complaint.category);
  const pri = getPriorityMeta(complaint.priority);
  const st = getStatusMeta(complaint.status);

  // Permitted status transitions strictly derived from StatusTransitionPolicy
  const availableStatusTransitions = (() => {
    const s = complaint.status;
    const list = [];
    if (isAdmin) {
      if (s === 'SUBMITTED') list.push('UNDER_REVIEW', 'REJECTED');
      if (s === 'UNDER_REVIEW') list.push('REJECTED'); // ASSIGNED uses Assignment API
      if (s === 'ASSIGNED') list.push('IN_PROGRESS', 'REJECTED');
      if (s === 'IN_PROGRESS') list.push('RESOLVED', 'ASSIGNED');
      if (s === 'RESOLVED') list.push('CLOSED', 'REOPENED');
      if (s === 'CLOSED') list.push('REOPENED');
      if (s === 'REJECTED') list.push('REOPENED');
      if (s === 'REOPENED') list.push('UNDER_REVIEW');
    } else if (isOfficer) {
      const canActOnComplaint =
        complaint.department?.id === user.departmentId &&
        (!complaint.officer || complaint.officer.id === user.id);
      if (canActOnComplaint) {
        if (s === 'ASSIGNED') list.push('IN_PROGRESS');
        if (s === 'IN_PROGRESS') list.push('RESOLVED', 'ASSIGNED');
      }
    } else if (isCitizen && complaint.citizen?.id === user.id) {
      if (s === 'RESOLVED') list.push('CLOSED');
    }
    return list;
  })();

  const canCitizenEdit = isCitizen && complaint.citizen?.id === user.id && complaint.status === 'SUBMITTED';
  const canCitizenWithdraw =
    isCitizen &&
    complaint.citizen?.id === user.id &&
    (complaint.status === 'SUBMITTED' || complaint.status === 'UNDER_REVIEW');
  const canCitizenAddPhotos =
    isCitizen &&
    complaint.citizen?.id === user.id &&
    ['SUBMITTED', 'UNDER_REVIEW', 'REOPENED'].includes(complaint.status);
  const canReopen =
    (isAdmin || (isCitizen && complaint.citizen?.id === user.id)) &&
    ['RESOLVED', 'CLOSED'].includes(complaint.status);
  const canCitizenFeedback =
    isCitizen && complaint.citizen?.id === user.id && ['RESOLVED', 'CLOSED'].includes(complaint.status);
  const canUploadEvidence =
    (isAdmin ||
      (isOfficer &&
        complaint.department?.id === user.departmentId &&
        (!complaint.officer || complaint.officer.id === user.id))) &&
    ['IN_PROGRESS', 'RESOLVED'].includes(complaint.status);

  // Action Handlers
  const handleSaveEdit = async (e) => {
    e.preventDefault();
    try {
      await api.updateComplaint(complaint.id, {
        ...editForm,
        latitude: Number(editForm.latitude),
        longitude: Number(editForm.longitude)
      });
      setIsEditing(false);
      setBanner({ type: 'success', message: 'Complaint details updated.' });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleWithdraw = async (e) => {
    e.preventDefault();
    try {
      await api.withdrawComplaint(complaint.id, withdrawReason);
      setShowWithdrawBox(false);
      setBanner({ type: 'success', message: 'Complaint withdrawn.' });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleReopen = async (e) => {
    e.preventDefault();
    try {
      await api.reopenComplaint(complaint.id, reopenReason);
      setShowReopenBox(false);
      setReopenReason('');
      setBanner({ type: 'success', message: 'Complaint reopened for further review.' });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleStatusSubmit = async (e) => {
    e.preventDefault();
    if (!statusTarget) return;
    try {
      await api.changeStatus(complaint.id, {
        newStatus: statusTarget,
        ...(statusRemarks.trim() ? { remarks: statusRemarks.trim() } : {})
      });
      setStatusTarget('');
      setStatusRemarks('');
      setBanner({ type: 'success', message: `Status updated to ${STATUS_META[statusTarget]?.label || statusTarget}.` });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleAssignSubmit = async (e) => {
    e.preventDefault();
    if (!assignDeptId) return;
    try {
      const payload = {
        departmentId: Number(assignDeptId),
        ...(assignOfficerId ? { officerId: Number(assignOfficerId) } : {}),
        ...(assignRemarks.trim() ? { remarks: assignRemarks.trim() } : {})
      };
      const isReassign = ['ASSIGNED', 'IN_PROGRESS'].includes(complaint.status);
      if (isReassign) {
        await api.reassignComplaint(complaint.id, payload);
      } else {
        await api.assignComplaint(complaint.id, payload);
      }
      setAssignRemarks('');
      setBanner({ type: 'success', message: isReassign ? 'Complaint reassigned.' : 'Complaint assigned to department.' });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleClassificationSave = async (e) => {
    e.preventDefault();
    try {
      await api.updateClassification(complaint.id, {
        category: classCategory,
        priority: classPriority
      });
      setBanner({ type: 'success', message: 'Classification updated.' });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleUploadMoreAttachments = async (e) => {
    e.preventDefault();
    if (moreFiles.length === 0) return;
    try {
      await api.uploadAttachments(complaint.id, moreFiles);
      setMoreFiles([]);
      setMoreFilesKey((k) => k + 1);
      setBanner({ type: 'success', message: 'Photos attached to complaint.' });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleUploadEvidence = async (e) => {
    e.preventDefault();
    if (!evidenceFile) return;
    try {
      await api.uploadEvidence(complaint.id, evidenceFile, evidenceDesc);
      setEvidenceFile(null);
      setEvidenceDesc('');
      setEvidenceFileKey((k) => k + 1);
      setBanner({
        type: 'success',
        message: 'Resolution evidence uploaded (Pending Admin approval before citizen visibility).'
      });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleReviewEvidence = async (evidenceId, decision) => {
    let remarks = '';
    if (decision === 'REJECT') {
      remarks = window.prompt('Enter rejection remarks (required for rejecting evidence):') || '';
      if (!remarks.trim()) return;
    }
    try {
      await api.reviewEvidence(complaint.id, evidenceId, {
        decision,
        ...(remarks.trim() ? { remarks: remarks.trim() } : {})
      });
      setBanner({ type: 'success', message: `Evidence marked ${decision === 'APPROVE' ? 'Approved' : 'Rejected'}.` });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleFeedbackSubmit = async (e) => {
    e.preventDefault();
    try {
      await api.submitFeedback(complaint.id, {
        rating: Number(fbRating),
        comment: fbComment.trim() || null,
        satisfied: Boolean(fbSatisfied)
      });
      setBanner({
        type: 'success',
        message: fbSatisfied
          ? 'Thank you! Your feedback has been saved and the complaint is closed.'
          : 'Your feedback has been recorded.'
      });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleReanalyzeAi = async () => {
    setAiLoading(true);
    try {
      const fresh = await api.reanalyzeAiPrediction(complaint.id);
      setAiPrediction(fresh);
      setAiDecision(fresh.status === 'COMPLETED' ? 'ACCEPT' : 'CORRECT');
      setAiCorrCategory(fresh.predictedCategory || complaint.category);
      setAiCorrPriority(fresh.predictedPriority || complaint.priority);
      setAiCorrDeptId(fresh.recommendedDepartment?.id ? String(fresh.recommendedDepartment.id) : '');
      const dups = await api.listDuplicates(complaint.id);
      setDuplicates(dups || []);
      setBanner({ type: 'success', message: 'AI analysis re-executed.' });
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    } finally {
      setAiLoading(false);
    }
  };

  const handleAiReviewSubmit = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        decision: aiDecision,
        ...(aiDecision === 'CORRECT'
          ? {
              ...(aiCorrCategory ? { category: aiCorrCategory } : {}),
              ...(aiCorrPriority ? { priority: aiCorrPriority } : {}),
              ...(aiCorrDeptId ? { departmentId: Number(aiCorrDeptId) } : {})
            }
          : {}),
        ...(aiReviewNotes.trim() ? { notes: aiReviewNotes.trim() } : {})
      };
      await api.reviewAiPrediction(complaint.id, payload);
      setBanner({ type: 'success', message: `AI prediction review (${aiDecision}) saved.` });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleDuplicateDecision = async (linkId, decision) => {
    try {
      await api.reviewDuplicate(complaint.id, linkId, decision);
      setBanner({ type: 'success', message: `Duplicate candidate ${decision.toLowerCase()}ed.` });
      loadAll();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  return (
    <div className="max-w-6xl mx-auto space-y-6 animate-fadeIn">
      {/* Top Back & Quick Citizen Actions */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <button
          type="button"
          onClick={onBack}
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-stone-600 hover:text-teal-700"
        >
          <ArrowLeft className="w-4 h-4" /> Back to Complaints
        </button>

        <div className="flex flex-wrap items-center gap-2">
          {canCitizenEdit && (
            <button
              type="button"
              onClick={() => setIsEditing(!isEditing)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl border border-stone-300 bg-white text-xs font-semibold text-stone-700 hover:bg-stone-50"
            >
              <Edit3 className="w-3.5 h-3.5" /> {isEditing ? 'Cancel Edit' : 'Edit Details'}
            </button>
          )}
          {canCitizenWithdraw && (
            <button
              type="button"
              onClick={() => setShowWithdrawBox(!showWithdrawBox)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl border border-rose-200 bg-rose-50 text-xs font-semibold text-rose-700 hover:bg-rose-100"
            >
              <Trash2 className="w-3.5 h-3.5" /> Withdraw Complaint
            </button>
          )}
          {canReopen && (
            <button
              type="button"
              onClick={() => setShowReopenBox(!showReopenBox)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl border border-amber-300 bg-amber-50 text-xs font-semibold text-amber-800 hover:bg-amber-100"
            >
              <RotateCcw className="w-3.5 h-3.5" /> Reopen Complaint
            </button>
          )}
        </div>
      </div>

      {banner && <AlertBanner type={banner.type} message={banner.message} onClose={() => setBanner(null)} />}

      {/* Withdraw Confirmation Drawer */}
      {showWithdrawBox && (
        <form onSubmit={handleWithdraw} className="bg-rose-50 border border-rose-200 rounded-2xl p-4 space-y-3">
          <h3 className="text-sm font-bold text-rose-900">Withdraw Complaint</h3>
          <p className="text-xs text-rose-800">
            Withdrawing transitions your complaint to Rejected/Withdrawn. You can only withdraw while Submitted or Under Review.
          </p>
          <input
            type="text"
            maxLength={500}
            value={withdrawReason}
            onChange={(e) => setWithdrawReason(e.target.value)}
            placeholder="Optional reason for withdrawing..."
            className="w-full px-3 py-2 rounded-xl border border-rose-300 bg-white text-sm"
          />
          <div className="flex justify-end gap-2">
            <button
              type="button"
              onClick={() => setShowWithdrawBox(false)}
              className="px-3 py-1.5 text-xs font-medium text-stone-600"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="px-4 py-1.5 rounded-lg bg-rose-700 text-white text-xs font-semibold"
            >
              Confirm Withdrawal
            </button>
          </div>
        </form>
      )}

      {/* Reopen Confirmation Drawer */}
      {showReopenBox && (
        <form onSubmit={handleReopen} className="bg-amber-50 border border-amber-200 rounded-2xl p-4 space-y-3">
          <h3 className="text-sm font-bold text-amber-900">Reopen Complaint</h3>
          <p className="text-xs text-amber-800">
            If the issue persists or was not properly resolved, provide a clear explanation below to reopen this ticket.
          </p>
          <textarea
            rows={2}
            required
            maxLength={1000}
            value={reopenReason}
            onChange={(e) => setReopenReason(e.target.value)}
            placeholder="Explain why this complaint needs to be reopened (required)..."
            className="w-full px-3 py-2 rounded-xl border border-amber-300 bg-white text-sm"
          />
          <div className="flex justify-end gap-2">
            <button
              type="button"
              onClick={() => setShowReopenBox(false)}
              className="px-3 py-1.5 text-xs font-medium text-stone-600"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="px-4 py-1.5 rounded-lg bg-amber-700 text-white text-xs font-semibold"
            >
              Submit Reopen Request
            </button>
          </div>
        </form>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* LEFT 7 COLUMNS: Complaint Details, Photos, Evidence, Feedback */}
        <div className="lg:col-span-7 space-y-6">
          {/* Primary Complaint Card or Inline Edit Form */}
          <div className="bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-4">
            {isEditing ? (
              <form onSubmit={handleSaveEdit} className="space-y-4">
                <h2 className="text-base font-bold text-stone-900">Edit Submitted Complaint</h2>
                <div>
                  <label className="block text-xs font-semibold text-stone-700 mb-1">Title *</label>
                  <input
                    type="text"
                    required
                    maxLength={200}
                    value={editForm.title}
                    onChange={(e) => setEditForm({ ...editForm, title: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl border border-stone-300 text-sm"
                  />
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-semibold text-stone-700 mb-1">Category</label>
                    <select
                      value={editForm.category}
                      onChange={(e) => setEditForm({ ...editForm, category: e.target.value })}
                      className="w-full px-3 py-2 rounded-xl border border-stone-300 text-sm bg-white"
                    >
                      {CATEGORIES.map((c) => (
                        <option key={c.value} value={c.value}>
                          {c.label}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-stone-700 mb-1">Address Text</label>
                    <input
                      type="text"
                      maxLength={500}
                      value={editForm.addressText}
                      onChange={(e) => setEditForm({ ...editForm, addressText: e.target.value })}
                      className="w-full px-3 py-2 rounded-xl border border-stone-300 text-sm"
                    />
                  </div>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-stone-700 mb-1">Description *</label>
                  <textarea
                    rows={4}
                    required
                    minLength={10}
                    maxLength={5000}
                    value={editForm.description}
                    onChange={(e) => setEditForm({ ...editForm, description: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl border border-stone-300 text-sm"
                  />
                </div>
                <div className="flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => setIsEditing(false)}
                    className="px-4 py-2 rounded-xl text-xs font-semibold text-stone-600 hover:bg-stone-100"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    className="px-5 py-2 rounded-xl bg-teal-700 text-white text-xs font-semibold"
                  >
                    Save Changes
                  </button>
                </div>
              </form>
            ) : (
              <>
                <div className="flex flex-wrap items-center gap-2">
                  <span className="text-xs font-mono font-bold text-teal-800 bg-teal-50 px-2.5 py-1 rounded-lg border border-teal-200">
                    {complaint.complaintNumber}
                  </span>
                  <span className={`text-xs font-semibold px-2.5 py-1 rounded-full border ${st.badge}`}>
                    {st.label}
                  </span>
                  <span className={`text-xs font-medium px-2.5 py-1 rounded-full border ${cat.badge}`}>
                    {cat.label}
                  </span>
                  <span className={`text-xs font-medium px-2.5 py-1 rounded-full border ${pri.badge}`}>
                    {pri.label} Priority
                  </span>
                  {complaint.reopenCount > 0 && (
                    <span className="text-xs font-medium px-2.5 py-1 rounded-full bg-orange-50 text-orange-800 border border-orange-200">
                      Reopened {complaint.reopenCount}x
                    </span>
                  )}
                </div>

                <h1 className="text-xl font-bold text-stone-900">{complaint.title}</h1>
                <p className="text-sm text-stone-700 leading-relaxed whitespace-pre-line">
                  {complaint.description}
                </p>

                {complaint.duplicateOfId && (
                  <div className="p-3 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-900 flex items-center justify-between">
                    <span>
                      Linked as a duplicate of complaint <strong>#{complaint.duplicateOfId}</strong>.
                    </span>
                    {onOpenComplaint && (
                      <button
                        type="button"
                        onClick={() => onOpenComplaint(complaint.duplicateOfId)}
                        className="font-semibold underline"
                      >
                        View Primary
                      </button>
                    )}
                  </div>
                )}

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-3 border-t border-stone-100 text-xs text-stone-600">
                  <div>
                    <span className="text-stone-400 block">Reported By</span>
                    <strong className="text-stone-800">{complaint.citizen?.fullName || '—'}</strong>
                  </div>
                  <div>
                    <span className="text-stone-400 block">Submitted On</span>
                    <strong className="text-stone-800">{formatDateTime(complaint.createdAt)}</strong>
                  </div>
                  <div>
                    <span className="text-stone-400 block">Assigned Department</span>
                    <strong className="text-stone-800">
                      {complaint.department ? `${complaint.department.name} (${complaint.department.code})` : 'Not yet assigned'}
                    </strong>
                  </div>
                  <div>
                    <span className="text-stone-400 block">Assigned Officer</span>
                    <strong className="text-stone-800">{complaint.officer?.fullName || 'Unassigned'}</strong>
                  </div>
                  {complaint.addressText && (
                    <div className="sm:col-span-2">
                      <span className="text-stone-400 block">Landmark / Address</span>
                      <strong className="text-stone-800">{complaint.addressText}</strong>
                    </div>
                  )}
                </div>

                <InteractiveCoordinateMap
                  latitude={complaint.latitude}
                  longitude={complaint.longitude}
                  readOnly
                  heightClass="h-52"
                />
              </>
            )}
          </div>

          {/* Citizen Photo Attachments */}
          <div className="bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-4">
            <h2 className="text-base font-bold text-stone-900">
              Submitted Photos ({complaint.attachments?.length || 0})
            </h2>

            {complaint.attachments && complaint.attachments.length > 0 ? (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                {complaint.attachments.map((att) => (
                  <div key={att.id} className="border border-stone-200 rounded-xl overflow-hidden bg-stone-50">
                    <ProtectedImage downloadUrl={att.downloadUrl} alt={att.originalName} />
                    <div className="px-3 py-2 text-xs flex items-center justify-between text-stone-600">
                      <span className="truncate font-medium">{att.originalName}</span>
                      <span className="text-stone-400 shrink-0 ml-2">{formatBytes(att.sizeBytes)}</span>
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <p className="text-xs text-stone-500">No citizen photos attached to this complaint.</p>
            )}

            {canCitizenAddPhotos && (
              <form onSubmit={handleUploadMoreAttachments} className="pt-3 border-t border-stone-100 flex flex-wrap items-center gap-3">
                <input
                  key={moreFilesKey}
                  type="file"
                  multiple
                  accept="image/jpeg,image/png,image/webp"
                  onChange={(e) => setMoreFiles(Array.from(e.target.files || []))}
                  className="text-xs text-stone-600 file:mr-3 file:py-1.5 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-teal-50 file:text-teal-800"
                />
                {moreFiles.length > 0 && (
                  <button
                    type="submit"
                    className="px-3.5 py-1.5 rounded-lg bg-teal-700 text-white text-xs font-semibold"
                  >
                    Upload {moreFiles.length} Photo(s)
                  </button>
                )}
              </form>
            )}
          </div>

          {/* Resolution Verification Evidence (Citizens see APPROVED only; Staff see all) */}
          <div className="bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="text-base font-bold text-stone-900">Resolution Proof & Evidence</h2>
                <p className="text-xs text-stone-500">
                  {isCitizen
                    ? 'Admin-approved completion photos uploaded by the field team.'
                    : 'Field officers must upload resolution evidence before marking a complaint Resolved.'}
                </p>
              </div>
            </div>

            {evidence.length > 0 ? (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                {evidence.map((ev) => (
                  <div key={ev.id} className="border border-stone-200 rounded-xl overflow-hidden bg-stone-50 flex flex-col">
                    <ProtectedImage downloadUrl={ev.downloadUrl} alt={ev.originalName} />
                    <div className="p-3 space-y-2 text-xs flex-1 flex flex-col justify-between">
                      <div>
                        <div className="flex items-center justify-between gap-2 mb-1">
                          <span className="font-semibold text-stone-800 truncate">{ev.originalName}</span>
                          <span
                            className={`px-2 py-0.5 rounded-full text-[11px] font-semibold border ${
                              ev.reviewStatus === 'APPROVED'
                                ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                                : ev.reviewStatus === 'REJECTED'
                                ? 'bg-rose-50 text-rose-800 border-rose-200'
                                : 'bg-amber-50 text-amber-800 border-amber-200'
                            }`}
                          >
                            {ev.reviewStatus}
                          </span>
                        </div>
                        {ev.description && <p className="text-stone-600">{ev.description}</p>}
                        {ev.reviewRemarks && (
                          <p className="text-rose-700 mt-1">Review note: {ev.reviewRemarks}</p>
                        )}
                      </div>

                      {isAdmin && ev.reviewStatus === 'PENDING' && (
                        <div className="flex items-center gap-2 pt-2 border-t border-stone-200">
                          <button
                            type="button"
                            onClick={() => handleReviewEvidence(ev.id, 'APPROVE')}
                            className="flex-1 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white font-semibold"
                          >
                            Approve
                          </button>
                          <button
                            type="button"
                            onClick={() => handleReviewEvidence(ev.id, 'REJECT')}
                            className="flex-1 py-1.5 rounded-lg bg-rose-600 hover:bg-rose-700 text-white font-semibold"
                          >
                            Reject
                          </button>
                        </div>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <p className="text-xs text-stone-500">No resolution evidence available yet.</p>
            )}

            {canUploadEvidence && (
              <form onSubmit={handleUploadEvidence} className="pt-4 border-t border-stone-100 space-y-3">
                <h3 className="text-xs font-bold text-stone-800">Upload Resolution Evidence</h3>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <input
                    key={evidenceFileKey}
                    type="file"
                    required
                    accept="image/jpeg,image/png,image/webp"
                    onChange={(e) => setEvidenceFile(e.target.files?.[0] || null)}
                    className="text-xs text-stone-600 file:mr-3 file:py-1.5 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-teal-50 file:text-teal-800"
                  />
                  <input
                    type="text"
                    value={evidenceDesc}
                    onChange={(e) => setEvidenceDesc(e.target.value)}
                    placeholder="Completion notes (optional)"
                    className="px-3 py-1.5 rounded-lg border border-stone-300 text-xs"
                  />
                </div>
                <button
                  type="submit"
                  className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-teal-700 hover:bg-teal-800 text-white text-xs font-semibold"
                >
                  <Upload className="w-3.5 h-3.5" /> Upload Evidence Photo
                </button>
              </form>
            )}
          </div>

          {/* Citizen Feedback Section */}
          {(feedback || canCitizenFeedback) && (
            <div className="bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-4">
              <h2 className="text-base font-bold text-stone-900">Resident Satisfaction & Feedback</h2>

              {feedback && !canCitizenFeedback && (
                <div className="p-4 rounded-xl bg-stone-50 border border-stone-200 space-y-1.5 text-sm">
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-amber-600">{'★'.repeat(feedback.rating)}</span>
                    <span className="text-xs text-stone-500">({feedback.rating}/5)</span>
                    <span
                      className={`text-xs px-2 py-0.5 rounded-full font-semibold ${
                        feedback.satisfied ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'
                      }`}
                    >
                      {feedback.satisfied ? 'Satisfied' : 'Not Satisfied'}
                    </span>
                  </div>
                  {feedback.comment && <p className="text-stone-700 text-xs">{feedback.comment}</p>}
                </div>
              )}

              {canCitizenFeedback && (
                <form onSubmit={handleFeedbackSubmit} className="space-y-3">
                  <div className="flex flex-wrap items-center gap-4">
                    <div>
                      <label className="block text-xs font-semibold text-stone-700 mb-1">Service Rating (1–5)</label>
                      <div className="flex gap-1">
                        {[1, 2, 3, 4, 5].map((num) => (
                          <button
                            key={num}
                            type="button"
                            onClick={() => setFbRating(num)}
                            className={`w-8 h-8 rounded-lg border text-sm font-bold ${
                              fbRating >= num
                                ? 'bg-amber-400 border-amber-500 text-white'
                                : 'bg-white border-stone-300 text-stone-500'
                            }`}
                          >
                            {num}
                          </button>
                        ))}
                      </div>
                    </div>

                    <div>
                      <label className="block text-xs font-semibold text-stone-700 mb-1">Are you satisfied?</label>
                      <select
                        value={fbSatisfied ? 'true' : 'false'}
                        onChange={(e) => setFbSatisfied(e.target.value === 'true')}
                        className="px-3 py-1.5 rounded-lg border border-stone-300 text-xs bg-white"
                      >
                        <option value="true">Yes, issue is resolved (auto-closes ticket)</option>
                        <option value="false">No, needs further attention</option>
                      </select>
                    </div>
                  </div>

                  <div>
                    <label className="block text-xs font-semibold text-stone-700 mb-1">Comments (Optional)</label>
                    <textarea
                      rows={2}
                      maxLength={1000}
                      value={fbComment}
                      onChange={(e) => setFbComment(e.target.value)}
                      placeholder="Share feedback on response time and resolution quality..."
                      className="w-full px-3 py-2 rounded-xl border border-stone-300 text-xs"
                    />
                  </div>

                  <button
                    type="submit"
                    className="px-4 py-2 rounded-xl bg-teal-700 hover:bg-teal-800 text-white text-xs font-semibold"
                  >
                    {feedback ? 'Update Feedback' : 'Submit Feedback'}
                  </button>
                </form>
              )}
            </div>
          )}
        </div>

        {/* RIGHT 5 COLUMNS: Lifecycle Controls, Admin AI/Duplicate Review, Status History */}
        <div className="lg:col-span-5 space-y-6">
          {/* Status Transition Box (Role-Guarded) */}
          {availableStatusTransitions.length > 0 && (
            <form
              onSubmit={handleStatusSubmit}
              className="bg-white rounded-2xl border border-stone-200 p-5 shadow-sm space-y-3"
            >
              <h2 className="text-sm font-bold text-stone-900">Update Complaint Status</h2>
              <div>
                <label className="block text-xs font-semibold text-stone-700 mb-1">Next Status</label>
                <select
                  required
                  value={statusTarget}
                  onChange={(e) => setStatusTarget(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-stone-300 text-sm bg-white"
                >
                  <option value="">Select next status...</option>
                  {availableStatusTransitions.map((stCode) => (
                    <option key={stCode} value={stCode}>
                      {STATUS_META[stCode]?.label || stCode}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-stone-700 mb-1">
                  Remarks {['REJECTED', 'REOPENED'].includes(statusTarget) ? '*' : '(Optional)'}
                </label>
                <textarea
                  rows={2}
                  required={['REJECTED', 'REOPENED'].includes(statusTarget)}
                  maxLength={1000}
                  value={statusRemarks}
                  onChange={(e) => setStatusRemarks(e.target.value)}
                  placeholder="Add status transition notes..."
                  className="w-full px-3 py-2 rounded-xl border border-stone-300 text-xs"
                />
              </div>
              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-teal-700 hover:bg-teal-800 text-white text-xs font-semibold"
              >
                Apply Status Change
              </button>
            </form>
          )}

          {/* Admin-Only Assignment / Reassignment Box */}
          {isAdmin &&
            ['SUBMITTED', 'UNDER_REVIEW', 'REOPENED', 'ASSIGNED', 'IN_PROGRESS'].includes(complaint.status) && (
              <form
                onSubmit={handleAssignSubmit}
                className="bg-white rounded-2xl border border-stone-200 p-5 shadow-sm space-y-3"
              >
                <h2 className="text-sm font-bold text-stone-900">
                  {['ASSIGNED', 'IN_PROGRESS'].includes(complaint.status)
                    ? 'Reassign Department / Officer'
                    : 'Assign to Department'}
                </h2>

                <div>
                  <label className="block text-xs font-semibold text-stone-700 mb-1">Department *</label>
                  <select
                    required
                    value={assignDeptId}
                    onChange={(e) => {
                      setAssignDeptId(e.target.value);
                      setAssignOfficerId('');
                    }}
                    className="w-full px-3 py-2 rounded-xl border border-stone-300 text-xs bg-white"
                  >
                    <option value="">Select active department...</option>
                    {departments.map((d) => (
                      <option key={d.id} value={d.id}>
                        {d.name} ({d.code})
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-stone-700 mb-1">
                    Field Officer (Optional)
                  </label>
                  <select
                    value={assignOfficerId}
                    onChange={(e) => setAssignOfficerId(e.target.value)}
                    disabled={!assignDeptId}
                    className="w-full px-3 py-2 rounded-xl border border-stone-300 text-xs bg-white disabled:bg-stone-100"
                  >
                    <option value="">Department Queue (Unassigned Officer)</option>
                    {deptOfficers.map((off) => (
                      <option key={off.id} value={off.id}>
                        {off.fullName} ({off.email})
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-stone-700 mb-1">Assignment Remarks</label>
                  <input
                    type="text"
                    maxLength={1000}
                    value={assignRemarks}
                    onChange={(e) => setAssignRemarks(e.target.value)}
                    placeholder="Instructions for department..."
                    className="w-full px-3 py-2 rounded-xl border border-stone-300 text-xs"
                  />
                </div>

                <button
                  type="submit"
                  className="w-full py-2.5 rounded-xl bg-sky-700 hover:bg-sky-800 text-white text-xs font-semibold"
                >
                  {['ASSIGNED', 'IN_PROGRESS'].includes(complaint.status) ? 'Confirm Reassignment' : 'Assign Complaint'}
                </button>
              </form>
            )}

          {/* Admin-Only Manual Classification Override */}
          {isAdmin && (
            <form
              onSubmit={handleClassificationSave}
              className="bg-white rounded-2xl border border-stone-200 p-5 shadow-sm space-y-3"
            >
              <h2 className="text-sm font-bold text-stone-900">Manual Classification Override</h2>
              <div className="grid grid-cols-2 gap-2.5">
                <div>
                  <label className="block text-[11px] font-semibold text-stone-600 mb-1">Category</label>
                  <select
                    value={classCategory}
                    onChange={(e) => setClassCategory(e.target.value)}
                    className="w-full px-2.5 py-2 rounded-xl border border-stone-300 text-xs bg-white"
                  >
                    {CATEGORIES.map((c) => (
                      <option key={c.value} value={c.value}>
                        {c.label}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-[11px] font-semibold text-stone-600 mb-1">Priority</label>
                  <select
                    value={classPriority}
                    onChange={(e) => setClassPriority(e.target.value)}
                    className="w-full px-2.5 py-2 rounded-xl border border-stone-300 text-xs bg-white"
                  >
                    {PRIORITIES.map((p) => (
                      <option key={p.value} value={p.value}>
                        {p.label}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
              <button
                type="submit"
                className="w-full py-2 rounded-xl border border-stone-300 bg-stone-50 hover:bg-stone-100 text-stone-800 text-xs font-semibold"
              >
                Save Classification
              </button>
            </form>
          )}

          {/* ADMIN-ONLY: AI Prediction & Duplicate Review Panel (Strictly hidden from Citizen & Officer) */}
          {isAdmin && (
            <div className="bg-white rounded-2xl border border-teal-200 p-5 shadow-sm space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-bold text-stone-900 flex items-center gap-1.5">
                  <Sparkles className="w-4 h-4 text-teal-700" /> AI Triage & Duplicate Review
                </h2>
                <button
                  type="button"
                  onClick={handleReanalyzeAi}
                  disabled={aiLoading}
                  className="inline-flex items-center gap-1 text-xs font-semibold text-teal-700 hover:text-teal-900"
                >
                  <RefreshCw className={`w-3.5 h-3.5 ${aiLoading ? 'animate-spin' : ''}`} /> Reanalyze
                </button>
              </div>

              {aiPrediction ? (
                <div className="space-y-3 text-xs">
                  <div className="p-3 rounded-xl bg-stone-50 border border-stone-200 space-y-1.5">
                    <div className="flex justify-between">
                      <span className="text-stone-500">AI Status / Review:</span>
                      <span className="font-semibold text-stone-800">
                        {aiPrediction.status} • {aiPrediction.reviewStatus}
                      </span>
                    </div>
                    {aiPrediction.predictedCategory && (
                      <div className="flex justify-between">
                        <span className="text-stone-500">Predicted Category:</span>
                        <span className="font-semibold">{getCategoryMeta(aiPrediction.predictedCategory).label}</span>
                      </div>
                    )}
                    {aiPrediction.predictedPriority && (
                      <div className="flex justify-between">
                        <span className="text-stone-500">Predicted Priority:</span>
                        <span className="font-semibold">{aiPrediction.predictedPriority}</span>
                      </div>
                    )}
                    {aiPrediction.recommendedDepartment && (
                      <div className="flex justify-between">
                        <span className="text-stone-500">Recommended Dept:</span>
                        <span className="font-semibold">{aiPrediction.recommendedDepartment.name}</span>
                      </div>
                    )}
                    {aiPrediction.confidence !== null && aiPrediction.confidence !== undefined && (
                      <div className="flex justify-between">
                        <span className="text-stone-500">Confidence:</span>
                        <span className="font-mono font-semibold">
                          {(aiPrediction.confidence * 100).toFixed(1)}%
                        </span>
                      </div>
                    )}
                    {aiPrediction.failureReason && (
                      <p className="text-rose-700 pt-1">Note: {aiPrediction.failureReason}</p>
                    )}
                  </div>

                  {aiPrediction.reviewStatus === 'PENDING' && (
                    <form onSubmit={handleAiReviewSubmit} className="space-y-2.5 pt-2 border-t border-stone-100">
                      <label className="block font-semibold text-stone-700">Admin AI Review Decision</label>
                      <select
                        value={aiDecision}
                        onChange={(e) => setAiDecision(e.target.value)}
                        className="w-full px-2.5 py-2 rounded-xl border border-stone-300 bg-white"
                      >
                        {aiPrediction.status === 'COMPLETED' && (
                          <option value="ACCEPT">Accept Prediction & Apply</option>
                        )}
                        <option value="CORRECT">Correct & Apply Values</option>
                        <option value="REJECT">Reject Prediction</option>
                      </select>

                      {aiDecision === 'CORRECT' && (
                        <div className="space-y-2">
                          <select
                            value={aiCorrCategory}
                            onChange={(e) => setAiCorrCategory(e.target.value)}
                            className="w-full px-2.5 py-1.5 rounded-lg border border-stone-300 bg-white"
                          >
                            <option value="">Category (unchanged)</option>
                            {CATEGORIES.map((c) => (
                              <option key={c.value} value={c.value}>
                                {c.label}
                              </option>
                            ))}
                          </select>
                          <select
                            value={aiCorrPriority}
                            onChange={(e) => setAiCorrPriority(e.target.value)}
                            className="w-full px-2.5 py-1.5 rounded-lg border border-stone-300 bg-white"
                          >
                            <option value="">Priority (unchanged)</option>
                            {PRIORITIES.map((p) => (
                              <option key={p.value} value={p.value}>
                                {p.label}
                              </option>
                            ))}
                          </select>
                          <select
                            value={aiCorrDeptId}
                            onChange={(e) => setAiCorrDeptId(e.target.value)}
                            className="w-full px-2.5 py-1.5 rounded-lg border border-stone-300 bg-white"
                          >
                            <option value="">Recommended Dept (none)</option>
                            {departments.map((d) => (
                              <option key={d.id} value={d.id}>
                                {d.name}
                              </option>
                            ))}
                          </select>
                        </div>
                      )}

                      <input
                        type="text"
                        maxLength={1000}
                        value={aiReviewNotes}
                        onChange={(e) => setAiReviewNotes(e.target.value)}
                        placeholder="Review notes (optional)"
                        className="w-full px-2.5 py-1.5 rounded-lg border border-stone-300"
                      />

                      <button
                        type="submit"
                        className="w-full py-2 rounded-xl bg-teal-700 text-white font-semibold"
                      >
                        Submit AI Review
                      </button>
                    </form>
                  )}
                </div>
              ) : (
                <p className="text-xs text-stone-500">No AI prediction record available yet.</p>
              )}

              {/* Duplicate Candidates */}
              <div className="pt-3 border-t border-stone-100 space-y-2">
                <h3 className="text-xs font-bold text-stone-800 flex items-center gap-1.5">
                  <CopyCheck className="w-3.5 h-3.5 text-teal-700" /> Potential Duplicates ({duplicates.length})
                </h3>
                {duplicates.length === 0 ? (
                  <p className="text-xs text-stone-500">No nearby duplicate candidates detected.</p>
                ) : (
                  <div className="space-y-2">
                    {duplicates.map((dup) => (
                      <div key={dup.id} className="p-3 rounded-xl bg-stone-50 border border-stone-200 text-xs space-y-2">
                        <div className="flex items-center justify-between">
                          <span className="font-mono font-bold text-teal-800">
                            {dup.candidate.complaintNumber}
                          </span>
                          <span className="font-semibold text-stone-700">
                            {(dup.similarityScore * 100).toFixed(0)}% match • {dup.reviewStatus}
                          </span>
                        </div>
                        <p className="text-stone-700 font-medium">{dup.candidate.title}</p>
                        {dup.reviewStatus === 'PENDING' && (
                          <div className="flex gap-2">
                            <button
                              type="button"
                              onClick={() => handleDuplicateDecision(dup.id, 'CONFIRM')}
                              className="flex-1 py-1 rounded-lg bg-teal-700 text-white font-semibold"
                            >
                              Confirm Duplicate
                            </button>
                            <button
                              type="button"
                              onClick={() => handleDuplicateDecision(dup.id, 'DISMISS')}
                              className="flex-1 py-1 rounded-lg border border-stone-300 bg-white text-stone-700 font-semibold"
                            >
                              Dismiss
                            </button>
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}

          {/* Status Timeline History */}
          <div className="bg-white rounded-2xl border border-stone-200 p-5 shadow-sm space-y-4">
            <h2 className="text-sm font-bold text-stone-900">Status History</h2>
            {history.length === 0 ? (
              <p className="text-xs text-stone-500">No status history entries recorded.</p>
            ) : (
              <ol className="relative border-l-2 border-stone-200 ml-2 space-y-4">
                {history.map((h) => (
                  <li key={h.id} className="ml-4">
                    <span className="absolute -left-[7px] w-3 h-3 rounded-full bg-teal-600 ring-4 ring-white" />
                    <div className="text-xs">
                      <p className="font-bold text-stone-900">
                        {STATUS_META[h.newStatus]?.label || h.newStatus}
                      </p>
                      <p className="text-stone-500 mt-0.5">
                        {formatDateTime(h.changedAt)}
                        {h.changedBy ? ` • by ${h.changedBy.fullName}` : ''}
                      </p>
                      {h.remarks && (
                        <p className="mt-1 p-2 rounded-lg bg-stone-50 border border-stone-200 text-stone-700">
                          {h.remarks}
                        </p>
                      )}
                    </div>
                  </li>
                ))}
              </ol>
            )}
          </div>

          {/* Assignment History (Staff Only) */}
          {(isAdmin || isOfficer) && assignments.length > 0 && (
            <div className="bg-white rounded-2xl border border-stone-200 p-5 shadow-sm space-y-3">
              <h2 className="text-sm font-bold text-stone-900">Assignment Log</h2>
              <div className="space-y-2 text-xs">
                {assignments.map((a) => (
                  <div key={a.id} className="p-3 rounded-xl bg-stone-50 border border-stone-200 space-y-1">
                    <div className="flex justify-between font-semibold text-stone-800">
                      <span>{a.department.name}</span>
                      <span className={a.active ? 'text-emerald-700' : 'text-stone-400'}>
                        {a.active ? 'Active' : 'Previous'}
                      </span>
                    </div>
                    <p className="text-stone-600">
                      Officer: {a.officer ? a.officer.fullName : 'Department Pool'} • Assigned by {a.assignedBy.fullName}
                    </p>
                    <p className="text-stone-400">{formatDateTime(a.assignedAt)}</p>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

// --- PAGE 5: SPATIAL MAP & HOTSPOTS (OFFICER & ADMIN ONLY) ---

function LocationsMapPage({ onOpenComplaint }) {
  const { api, user } = useAuth();
  const [markersResp, setMarkersResp] = useState({ markers: [], returned: 0, total: 0, truncated: false });
  const [hotspots, setHotspots] = useState([]);
  const [selectedMarker, setSelectedMarker] = useState(null);
  const [showHotspots, setShowHotspots] = useState(true);
  const [category, setCategory] = useState('');
  const [priority, setPriority] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadSpatialData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = {
        ...(category ? { category: [category] } : {}),
        ...(priority ? { priority: [priority] } : {})
      };
      const [mData, hData] = await Promise.all([
        api.getLocationMarkers(params),
        api.getLocationHotspots({ ...params, minCount: 1 })
      ]);
      setMarkersResp(mData);
      setHotspots(hData || []);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, [api, category, priority]);

  useEffect(() => {
    loadSpatialData();
  }, [loadSpatialData]);

  const initialCenter = markersResp.markers?.[0] || { latitude: 12.3051, longitude: 76.6551 };

  return (
    <div className="space-y-6 animate-fadeIn">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-stone-900">Spatial Incident Map & Hotspots</h1>
          <p className="text-sm text-stone-600 mt-0.5">
            {user.role === 'DEPARTMENT_OFFICER'
              ? 'Geographic view of incidents assigned to your department.'
              : 'City-wide spatial distribution and hotspot density cells.'}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <select
            value={category}
            onChange={(e) => setCategory(e.target.value)}
            className="px-3 py-2 rounded-xl border border-stone-300 bg-white text-xs font-medium"
          >
            <option value="">All Categories</option>
            {CATEGORIES.map((c) => (
              <option key={c.value} value={c.value}>
                {c.label}
              </option>
            ))}
          </select>

          <select
            value={priority}
            onChange={(e) => setPriority(e.target.value)}
            className="px-3 py-2 rounded-xl border border-stone-300 bg-white text-xs font-medium"
          >
            <option value="">All Priorities</option>
            {PRIORITIES.map((p) => (
              <option key={p.value} value={p.value}>
                {p.label}
              </option>
            ))}
          </select>

          <button
            type="button"
            onClick={() => setShowHotspots(!showHotspots)}
            className={`px-3 py-2 rounded-xl border text-xs font-semibold ${
              showHotspots
                ? 'bg-teal-700 border-teal-700 text-white'
                : 'bg-white border-stone-300 text-stone-700'
            }`}
          >
            {showHotspots ? 'Hide Hotspot Grid' : 'Show Hotspot Grid'}
          </button>
        </div>
      </div>

      {error && <AlertBanner type="error" message={error} onClose={() => setError('')} />}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-8 bg-white rounded-2xl border border-stone-200 p-4 shadow-sm space-y-3">
          {loading ? (
            <div className="h-[460px] bg-stone-100 rounded-xl animate-pulse" />
          ) : (
            <InteractiveCoordinateMap
              latitude={initialCenter.latitude}
              longitude={initialCenter.longitude}
              markers={markersResp.markers || []}
              hotspots={showHotspots ? hotspots : []}
              onSelectMarker={(m) => setSelectedMarker(m)}
              readOnly
              heightClass="h-[460px]"
            />
          )}
          <div className="flex items-center justify-between text-xs text-stone-500">
            <span>
              Showing <strong>{markersResp.returned}</strong> of <strong>{markersResp.total}</strong> mapped complaints
              {markersResp.truncated ? ' (capped at server limit)' : ''}
            </span>
            <span>Click any map pin to inspect complaint details</span>
          </div>
        </div>

        <div className="lg:col-span-4 space-y-4">
          {selectedMarker ? (
            <div className="bg-white rounded-2xl border border-teal-200 p-5 shadow-sm space-y-3">
              <div className="flex items-center justify-between">
                <span className="text-xs font-mono font-bold text-teal-800 bg-teal-50 px-2.5 py-0.5 rounded border border-teal-200">
                  {selectedMarker.complaintNumber}
                </span>
                <button
                  type="button"
                  onClick={() => setSelectedMarker(null)}
                  className="text-stone-400 hover:text-stone-700"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
              <h3 className="text-base font-bold text-stone-900">{selectedMarker.title}</h3>
              <div className="flex flex-wrap gap-2">
                <span className={`text-xs px-2.5 py-0.5 rounded-full border ${getCategoryMeta(selectedMarker.category).badge}`}>
                  {getCategoryMeta(selectedMarker.category).label}
                </span>
                <span className={`text-xs px-2.5 py-0.5 rounded-full border ${getStatusMeta(selectedMarker.status).badge}`}>
                  {getStatusMeta(selectedMarker.status).label}
                </span>
              </div>
              <p className="text-xs font-mono text-stone-500">
                Coordinates: {selectedMarker.latitude}, {selectedMarker.longitude}
              </p>
              <button
                type="button"
                onClick={() => onOpenComplaint(selectedMarker.id)}
                className="w-full py-2.5 rounded-xl bg-teal-700 hover:bg-teal-800 text-white text-xs font-semibold"
              >
                Open Full Complaint Workspace
              </button>
            </div>
          ) : (
            <div className="bg-white rounded-2xl border border-stone-200 p-5 text-center text-xs text-stone-500">
              Select a marker on the map to inspect its details and open the ticket.
            </div>
          )}

          {/* Top Hotspot Cells */}
          <div className="bg-white rounded-2xl border border-stone-200 p-5 shadow-sm space-y-3">
            <h3 className="text-sm font-bold text-stone-900">Top Concentration Cells ({hotspots.length})</h3>
            {hotspots.length === 0 ? (
              <p className="text-xs text-stone-500">No spatial hotspots found for the active filters.</p>
            ) : (
              <div className="space-y-2 max-h-64 overflow-y-auto">
                {hotspots.slice(0, 10).map((h, i) => (
                  <div
                    key={`${h.cellLatIndex}-${h.cellLngIndex}-${i}`}
                    className="flex items-center justify-between p-2.5 rounded-xl bg-stone-50 border border-stone-200 text-xs"
                  >
                    <span className="font-mono text-stone-600">
                      {h.centerLatitude.toFixed(4)}, {h.centerLongitude.toFixed(4)}
                    </span>
                    <span className="font-bold text-teal-800 bg-teal-50 px-2.5 py-0.5 rounded-full border border-teal-200">
                      {h.count} issues
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

// --- PAGE 6: ANALYTICS & WORKLOAD (OFFICER & ADMIN ONLY) ---

function AnalyticsPage() {
  const { api, user } = useAuth();
  const isAdmin = user.role === 'ADMIN';

  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [granularity, setGranularity] = useState('DAY');

  const [summary, setSummary] = useState(null);
  const [byCategory, setByCategory] = useState([]);
  const [byDepartment, setByDepartment] = useState([]);
  const [byPriority, setByPriority] = useState([]);
  const [resTime, setResTime] = useState(null);
  const [trends, setTrends] = useState([]);
  const [deptWorkload, setDeptWorkload] = useState(null);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadAnalytics = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const rangeParams = {
        ...(fromDate ? { from: fromDate } : {}),
        ...(toDate ? { to: toDate } : {})
      };
      const [sumData, catData, deptData, priData, resData, trendData] = await Promise.all([
        api.getAnalyticsSummary(rangeParams),
        api.getAnalyticsByCategory(rangeParams),
        api.getAnalyticsByDepartment(rangeParams),
        api.getAnalyticsByPriority(rangeParams),
        api.getAnalyticsResolutionTime(rangeParams),
        api.getAnalyticsTrends({ ...rangeParams, granularity })
      ]);
      setSummary(sumData);
      setByCategory(catData || []);
      setByDepartment(deptData || []);
      setByPriority(priData || []);
      setResTime(resData);
      setTrends(trendData || []);

      if (user.departmentId) {
        api.getDepartmentWorkload(user.departmentId).then(setDeptWorkload).catch(() => {});
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, [api, fromDate, toDate, granularity, user.departmentId]);

  useEffect(() => {
    loadAnalytics();
  }, [loadAnalytics]);

  const maxCatCount = Math.max(1, ...byCategory.map((i) => i.count));
  const maxDeptCount = Math.max(1, ...byDepartment.map((i) => i.count));

  return (
    <div className="space-y-6 animate-fadeIn">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-stone-900">Service Performance & Analytics</h1>
          <p className="text-sm text-stone-600 mt-0.5">
            {isAdmin
              ? 'Municipal-wide complaint volume, resolution turnaround, and departmental distribution.'
              : 'Departmental workload, resolution metrics, and submission trends.'}
          </p>
        </div>

        {/* Date Range & Trend Granularity Controls */}
        <div className="flex flex-wrap items-center gap-2 bg-white p-2 rounded-2xl border border-stone-200 text-xs">
          <label className="text-stone-500 pl-1">From:</label>
          <input
            type="date"
            value={fromDate}
            onChange={(e) => setFromDate(e.target.value)}
            className="px-2.5 py-1.5 rounded-lg border border-stone-300"
          />
          <label className="text-stone-500">To:</label>
          <input
            type="date"
            value={toDate}
            onChange={(e) => setToDate(e.target.value)}
            className="px-2.5 py-1.5 rounded-lg border border-stone-300"
          />
          <select
            value={granularity}
            onChange={(e) => setGranularity(e.target.value)}
            className="px-2.5 py-1.5 rounded-lg border border-stone-300 bg-white"
          >
            <option value="DAY">Daily Trends</option>
            <option value="WEEK">Weekly Trends</option>
            <option value="MONTH">Monthly Trends</option>
          </select>
        </div>
      </div>

      {error && <AlertBanner type="error" message={error} onClose={() => setError('')} />}

      {loading ? (
        <div className="grid grid-cols-1 sm:grid-cols-4 gap-4">
          {[1, 2, 3, 4].map((n) => (
            <div key={n} className="h-28 bg-white rounded-2xl border border-stone-200 animate-pulse" />
          ))}
        </div>
      ) : (
        <>
          {/* Summary KPI Cards from /analytics/summary & /analytics/resolution-time */}
          {summary && (
            <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
              <div className="bg-white rounded-2xl border border-stone-200 p-5 shadow-sm">
                <p className="text-xs font-semibold text-stone-500">Total Complaints</p>
                <p className="text-3xl font-bold text-stone-900 mt-1">{summary.total}</p>
              </div>
              <div className="bg-white rounded-2xl border border-stone-200 p-5 shadow-sm">
                <p className="text-xs font-semibold text-stone-500">Active / Pending</p>
                <p className="text-3xl font-bold text-amber-700 mt-1">{summary.pending}</p>
              </div>
              <div className="bg-white rounded-2xl border border-stone-200 p-5 shadow-sm">
                <p className="text-xs font-semibold text-stone-500">Resolved & Closed</p>
                <p className="text-3xl font-bold text-emerald-700 mt-1">{summary.resolved}</p>
              </div>
              <div className="bg-white rounded-2xl border border-stone-200 p-5 shadow-sm">
                <p className="text-xs font-semibold text-stone-500">Avg Resolution Time</p>
                <p className="text-3xl font-bold text-teal-800 mt-1">
                  {resTime && resTime.resolvedCount > 0 ? `${resTime.averageHours.toFixed(1)}h` : '—'}
                </p>
                {resTime && resTime.resolvedCount > 0 && (
                  <p className="text-[11px] text-stone-500 mt-1">
                    Min {resTime.minHours.toFixed(1)}h • Max {resTime.maxHours.toFixed(1)}h
                  </p>
                )}
              </div>
            </div>
          )}

          {/* Department Officer Workload Card (When Officer belongs to a Department) */}
          {deptWorkload && (
            <div className="bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <h2 className="text-base font-bold text-stone-900">
                    {deptWorkload.departmentName} — Officer Workload
                  </h2>
                  <p className="text-xs text-stone-500">
                    {deptWorkload.openComplaints} open complaints out of {deptWorkload.totalComplaints} total
                  </p>
                </div>
              </div>
              {deptWorkload.officers?.length > 0 && (
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                  {deptWorkload.officers.map((off) => (
                    <div key={off.officerId} className="p-3.5 rounded-xl bg-stone-50 border border-stone-200 flex items-center justify-between">
                      <span className="text-xs font-semibold text-stone-800">{off.officerName}</span>
                      <span className="text-xs font-bold text-teal-800 bg-teal-50 px-2.5 py-0.5 rounded-full border border-teal-200">
                        {off.openComplaints} open
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}

          {/* Category & Department Breakdown Charts */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <div className="bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-4">
              <h2 className="text-base font-bold text-stone-900">Complaints by Category</h2>
              {byCategory.length === 0 ? (
                <p className="text-xs text-stone-500">No category data for selected window.</p>
              ) : (
                <div className="space-y-3">
                  {byCategory.map((item) => (
                    <div key={item.key} className="space-y-1">
                      <div className="flex justify-between text-xs font-medium">
                        <span className="text-stone-700">{item.label || item.key}</span>
                        <span className="font-bold text-stone-900">{item.count}</span>
                      </div>
                      <div className="w-full h-2.5 bg-stone-100 rounded-full overflow-hidden">
                        <div
                          style={{ width: `${Math.round((item.count / maxCatCount) * 100)}%` }}
                          className="h-full bg-teal-600 rounded-full"
                        />
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-4">
              <h2 className="text-base font-bold text-stone-900">Complaints by Department</h2>
              {byDepartment.length === 0 ? (
                <p className="text-xs text-stone-500">No department data for selected window.</p>
              ) : (
                <div className="space-y-3">
                  {byDepartment.map((item) => (
                    <div key={item.key} className="space-y-1">
                      <div className="flex justify-between text-xs font-medium">
                        <span className="text-stone-700">{item.label || item.key}</span>
                        <span className="font-bold text-stone-900">{item.count}</span>
                      </div>
                      <div className="w-full h-2.5 bg-stone-100 rounded-full overflow-hidden">
                        <div
                          style={{ width: `${Math.round((item.count / maxDeptCount) * 100)}%` }}
                          className="h-full bg-sky-600 rounded-full"
                        />
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>

          {/* Priority Distribution & Trends Table */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
            <div className="lg:col-span-4 bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-3">
              <h2 className="text-base font-bold text-stone-900">Priority Breakdown</h2>
              {byPriority.map((p) => (
                <div
                  key={p.key}
                  className="flex items-center justify-between p-3 rounded-xl bg-stone-50 border border-stone-200 text-xs"
                >
                  <span className="font-semibold text-stone-800">{p.label || p.key}</span>
                  <span className="font-bold text-stone-900">{p.count}</span>
                </div>
              ))}
            </div>

            <div className="lg:col-span-8 bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-3">
              <h2 className="text-base font-bold text-stone-900">Created vs. Resolved Trends ({granularity})</h2>
              {trends.length === 0 ? (
                <p className="text-xs text-stone-500">No trend points recorded in this period.</p>
              ) : (
                <div className="overflow-x-auto max-h-64">
                  <table className="w-full text-left text-xs border-collapse">
                    <thead>
                      <tr className="border-b border-stone-200 text-stone-500">
                        <th className="py-2 px-3">Period</th>
                        <th className="py-2 px-3">Created</th>
                        <th className="py-2 px-3">Resolved</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-stone-100">
                      {trends.map((t) => (
                        <tr key={t.period}>
                          <td className="py-2 px-3 font-mono font-medium text-stone-800">{t.period}</td>
                          <td className="py-2 px-3 font-semibold text-sky-700">{t.created}</td>
                          <td className="py-2 px-3 font-semibold text-emerald-700">{t.resolved}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </div>
        </>
      )}
    </div>
  );
}

// --- PAGE 7: ADMIN — DEPARTMENTS & USERS MANAGEMENT (ADMIN ONLY) ---

function AdminManagementPage() {
  const { api, user: currentUser } = useAuth();
  const [subTab, setSubTab] = useState('departments'); // 'departments' | 'users'
  const [banner, setBanner] = useState(null);

  // Departments state
  const [departments, setDepartments] = useState([]);
  const [deptForm, setDeptForm] = useState({ name: '', code: '', description: '', active: true });
  const [editingDeptId, setEditingDeptId] = useState(null);

  // Users state
  const [usersPage, setUsersPage] = useState(null);
  const [userPageNum, setUserPageNum] = useState(0);
  const [userKeyword, setUserKeyword] = useState('');
  const [userRoleFilter, setUserRoleFilter] = useState('');
  const [officerDeptSelection, setOfficerDeptSelection] = useState({});
  const [newUserForm, setNewUserForm] = useState({
    email: '',
    password: '',
    fullName: '',
    phone: '',
    role: 'DEPARTMENT_OFFICER',
    departmentId: ''
  });

  const loadDepartments = useCallback(async () => {
    try {
      const list = await api.listDepartments(false);
      setDepartments(list || []);
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  }, [api]);

  const loadUsers = useCallback(async () => {
    try {
      const res = await api.listUsers({
        page: userPageNum,
        size: 10,
        ...(userKeyword.trim() ? { keyword: userKeyword.trim() } : {}),
        ...(userRoleFilter ? { role: userRoleFilter } : {})
      });
      setUsersPage(res);
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  }, [api, userPageNum, userKeyword, userRoleFilter]);

  useEffect(() => {
    loadDepartments();
    loadUsers();
  }, [loadDepartments, loadUsers]);

  const handleDeptSubmit = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        name: deptForm.name.trim(),
        code: deptForm.code.trim().toUpperCase(),
        description: deptForm.description.trim() || null,
        active: Boolean(deptForm.active)
      };
      if (editingDeptId) {
        await api.updateDepartment(editingDeptId, payload);
        setBanner({ type: 'success', message: 'Department updated.' });
      } else {
        await api.createDepartment(payload);
        setBanner({ type: 'success', message: 'Department created.' });
      }
      setEditingDeptId(null);
      setDeptForm({ name: '', code: '', description: '', active: true });
      loadDepartments();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleCreateUser = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        email: newUserForm.email.trim(),
        password: newUserForm.password,
        fullName: newUserForm.fullName.trim(),
        ...(newUserForm.phone.trim() ? { phone: newUserForm.phone.trim() } : {}),
        role: newUserForm.role,
        ...(newUserForm.role === 'DEPARTMENT_OFFICER' ? { departmentId: Number(newUserForm.departmentId) } : {})
      };
      await api.createUser(payload);
      setNewUserForm({
        email: '',
        password: '',
        fullName: '',
        phone: '',
        role: 'DEPARTMENT_OFFICER',
        departmentId: ''
      });
      setBanner({ type: 'success', message: 'User account created.' });
      loadUsers();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleToggleUserStatus = async (u) => {
    try {
      await api.updateUserStatus(u.id, { enabled: !u.enabled });
      setBanner({ type: 'success', message: `User ${u.fullName} ${!u.enabled ? 'enabled' : 'disabled'}.` });
      loadUsers();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handleRoleChange = async (u, nextRole, nextDeptId) => {
    try {
      await api.updateUserRole(u.id, {
        role: nextRole,
        departmentId: nextRole === 'DEPARTMENT_OFFICER' ? Number(nextDeptId) : null
      });
      setBanner({ type: 'success', message: `Updated role for ${u.fullName}.` });
      loadUsers();
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  return (
    <div className="space-y-6 animate-fadeIn">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-stone-900">Municipal Administration</h1>
          <p className="text-sm text-stone-600 mt-0.5">
            Manage city departments, provision department officers, and administer user roles.
          </p>
        </div>

        <div className="flex gap-1 p-1 bg-stone-200/70 rounded-xl">
          <button
            type="button"
            onClick={() => setSubTab('departments')}
            className={`px-4 py-2 rounded-lg text-xs font-semibold ${
              subTab === 'departments' ? 'bg-white text-stone-900 shadow-sm' : 'text-stone-600'
            }`}
          >
            Departments ({departments.length})
          </button>
          <button
            type="button"
            onClick={() => setSubTab('users')}
            className={`px-4 py-2 rounded-lg text-xs font-semibold ${
              subTab === 'users' ? 'bg-white text-stone-900 shadow-sm' : 'text-stone-600'
            }`}
          >
            Users & Officers
          </button>
        </div>
      </div>

      {banner && <AlertBanner type={banner.type} message={banner.message} onClose={() => setBanner(null)} />}

      {subTab === 'departments' ? (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <form
            onSubmit={handleDeptSubmit}
            className="lg:col-span-5 bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-4 h-fit"
          >
            <h2 className="text-base font-bold text-stone-900">
              {editingDeptId ? 'Edit Department' : 'Create Department'}
            </h2>
            <div>
              <label className="block text-xs font-semibold text-stone-700 mb-1">Department Name *</label>
              <input
                type="text"
                required
                maxLength={150}
                value={deptForm.name}
                onChange={(e) => setDeptForm({ ...deptForm, name: e.target.value })}
                placeholder="Public Works Department"
                className="w-full px-3 py-2 rounded-xl border border-stone-300 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-stone-700 mb-1">
                Code * <span className="font-normal text-stone-400">(2–30 uppercase letters, digits, _)</span>
              </label>
              <input
                type="text"
                required
                pattern="^[A-Z0-9_]{2,30}$"
                value={deptForm.code}
                onChange={(e) => setDeptForm({ ...deptForm, code: e.target.value.toUpperCase() })}
                placeholder="PWD_ROADS"
                className="w-full px-3 py-2 rounded-xl border border-stone-300 text-sm font-mono"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-stone-700 mb-1">Description</label>
              <textarea
                rows={2}
                maxLength={1000}
                value={deptForm.description}
                onChange={(e) => setDeptForm({ ...deptForm, description: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-stone-300 text-sm"
              />
            </div>
            <label className="flex items-center gap-2 text-xs font-semibold text-stone-700">
              <input
                type="checkbox"
                checked={deptForm.active}
                onChange={(e) => setDeptForm({ ...deptForm, active: e.target.checked })}
              />
              Department is Active
            </label>
            <div className="flex justify-end gap-2">
              {editingDeptId && (
                <button
                  type="button"
                  onClick={() => {
                    setEditingDeptId(null);
                    setDeptForm({ name: '', code: '', description: '', active: true });
                  }}
                  className="px-3 py-2 text-xs font-semibold text-stone-600"
                >
                  Cancel
                </button>
              )}
              <button
                type="submit"
                className="px-5 py-2 rounded-xl bg-teal-700 text-white text-xs font-semibold"
              >
                {editingDeptId ? 'Update Department' : 'Create Department'}
              </button>
            </div>
          </form>

          <div className="lg:col-span-7 space-y-3">
            {departments.map((d) => (
              <div
                key={d.id}
                className="bg-white rounded-2xl border border-stone-200 p-4 shadow-sm flex items-center justify-between gap-4"
              >
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-xs font-bold text-teal-800 bg-teal-50 px-2 py-0.5 rounded border border-teal-200">
                      {d.code}
                    </span>
                    <span
                      className={`text-[11px] font-semibold px-2 py-0.5 rounded-full ${
                        d.active ? 'bg-emerald-50 text-emerald-700' : 'bg-stone-100 text-stone-500'
                      }`}
                    >
                      {d.active ? 'Active' : 'Inactive'}
                    </span>
                  </div>
                  <h3 className="text-sm font-bold text-stone-900 mt-1">{d.name}</h3>
                  {d.description && <p className="text-xs text-stone-500 mt-0.5">{d.description}</p>}
                </div>

                <button
                  type="button"
                  onClick={() => {
                    setEditingDeptId(d.id);
                    setDeptForm({
                      name: d.name,
                      code: d.code,
                      description: d.description || '',
                      active: d.active
                    });
                  }}
                  className="px-3 py-1.5 rounded-lg border border-stone-300 text-xs font-semibold text-stone-700 hover:bg-stone-50"
                >
                  Edit
                </button>
              </div>
            ))}
          </div>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* Provision Staff / User Form */}
          <form
            onSubmit={handleCreateUser}
            className="lg:col-span-4 bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-3 h-fit"
          >
            <h2 className="text-base font-bold text-stone-900">Provision User / Officer</h2>
            <div>
              <label className="block text-xs font-semibold text-stone-700 mb-1">Full Name *</label>
              <input
                type="text"
                required
                value={newUserForm.fullName}
                onChange={(e) => setNewUserForm({ ...newUserForm, fullName: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-stone-300 text-xs"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-stone-700 mb-1">Email *</label>
              <input
                type="email"
                required
                value={newUserForm.email}
                onChange={(e) => setNewUserForm({ ...newUserForm, email: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-stone-300 text-xs"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-stone-700 mb-1">Phone (optional)</label>
              <input
                type="tel"
                maxLength={25}
                value={newUserForm.phone}
                onChange={(e) => setNewUserForm({ ...newUserForm, phone: e.target.value })}
                placeholder="+91 9876543210"
                className="w-full px-3 py-2 rounded-xl border border-stone-300 text-xs"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-stone-700 mb-1">Temporary Password * (8+ chars)</label>
              <input
                type="password"
                required
                minLength={8}
                maxLength={72}
                value={newUserForm.password}
                onChange={(e) => setNewUserForm({ ...newUserForm, password: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-stone-300 text-xs"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-stone-700 mb-1">Role *</label>
              <select
                value={newUserForm.role}
                onChange={(e) => setNewUserForm({ ...newUserForm, role: e.target.value })}
                className="w-full px-3 py-2 rounded-xl border border-stone-300 text-xs bg-white"
              >
                <option value="DEPARTMENT_OFFICER">Department Officer</option>
                <option value="ADMIN">Admin</option>
                <option value="CITIZEN">Citizen</option>
              </select>
            </div>
            {newUserForm.role === 'DEPARTMENT_OFFICER' && (
              <div>
                <label className="block text-xs font-semibold text-stone-700 mb-1">Assigned Department *</label>
                <select
                  required
                  value={newUserForm.departmentId}
                  onChange={(e) => setNewUserForm({ ...newUserForm, departmentId: e.target.value })}
                  className="w-full px-3 py-2 rounded-xl border border-stone-300 text-xs bg-white"
                >
                  <option value="">Select department...</option>
                  {departments
                    .filter((d) => d.active)
                    .map((d) => (
                      <option key={d.id} value={d.id}>
                        {d.name}
                      </option>
                    ))}
                </select>
              </div>
            )}
            <button
              type="submit"
              className="w-full py-2.5 rounded-xl bg-teal-700 text-white text-xs font-semibold"
            >
              Create Account
            </button>
          </form>

          {/* Users Directory */}
          <div className="lg:col-span-8 bg-white rounded-2xl border border-stone-200 p-5 shadow-sm space-y-4">
            <div className="flex flex-wrap gap-2">
              <input
                type="text"
                value={userKeyword}
                onChange={(e) => {
                  setUserKeyword(e.target.value);
                  setUserPageNum(0);
                }}
                placeholder="Search by name or email..."
                className="flex-1 min-w-[180px] px-3 py-2 rounded-xl border border-stone-300 text-xs"
              />
              <select
                value={userRoleFilter}
                onChange={(e) => {
                  setUserRoleFilter(e.target.value);
                  setUserPageNum(0);
                }}
                className="px-3 py-2 rounded-xl border border-stone-300 text-xs bg-white"
              >
                <option value="">All Roles</option>
                <option value="CITIZEN">Citizen</option>
                <option value="DEPARTMENT_OFFICER">Department Officer</option>
                <option value="ADMIN">Admin</option>
              </select>
            </div>

            {usersPage && (
              <>
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs border-collapse">
                    <thead>
                      <tr className="border-b border-stone-200 text-stone-500">
                        <th className="py-2 px-3">User</th>
                        <th className="py-2 px-3">Role & Dept</th>
                        <th className="py-2 px-3">Status</th>
                        <th className="py-2 px-3 text-right">Actions</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-stone-100">
                      {usersPage.content.map((u) => {
                        const isSelf = u.id === currentUser.id;
                        const deptName = departments.find((d) => d.id === u.departmentId)?.name;
                        return (
                          <tr key={u.id}>
                            <td className="py-3 px-3">
                              <p className="font-bold text-stone-900">{u.fullName}</p>
                              <p className="text-stone-500">{u.email}</p>
                            </td>
                            <td className="py-3 px-3">
                              <span className="font-semibold text-stone-800">{u.role}</span>
                              {deptName && <span className="block text-stone-500">{deptName}</span>}
                            </td>
                            <td className="py-3 px-3">
                              <span
                                className={`px-2 py-0.5 rounded-full font-semibold ${
                                  u.enabled ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'
                                }`}
                              >
                                {u.enabled ? 'Active' : 'Disabled'}
                              </span>
                            </td>
                            <td className="py-3 px-3 text-right space-x-2">
                              {!isSelf && u.role !== 'ADMIN' && (
                                u.role === 'CITIZEN' ? (
                                  departments.some((d) => d.active) && (
                                    <span className="inline-flex items-center gap-1.5">
                                      <select
                                        aria-label={`Select department for ${u.fullName}`}
                                        value={
                                          officerDeptSelection[u.id] ??
                                          String(departments.find((d) => d.active)?.id || '')
                                        }
                                        onChange={(e) =>
                                          setOfficerDeptSelection((prev) => ({
                                            ...prev,
                                            [u.id]: e.target.value
                                          }))
                                        }
                                        className="px-2 py-1 rounded-lg border border-stone-300 bg-white text-stone-700 text-xs"
                                      >
                                        {departments
                                          .filter((d) => d.active)
                                          .map((d) => (
                                            <option key={d.id} value={d.id}>
                                              {d.code}
                                            </option>
                                          ))}
                                      </select>
                                      <button
                                        type="button"
                                        onClick={() => {
                                          const chosenId =
                                            officerDeptSelection[u.id] ??
                                            departments.find((d) => d.active)?.id;
                                          if (chosenId) {
                                            handleRoleChange(u, 'DEPARTMENT_OFFICER', chosenId);
                                          }
                                        }}
                                        className="px-2.5 py-1 rounded-lg border border-stone-300 text-stone-700 hover:bg-stone-50 font-medium"
                                      >
                                        Make Officer
                                      </button>
                                    </span>
                                  )
                                ) : (
                                  <button
                                    type="button"
                                    onClick={() => handleRoleChange(u, 'CITIZEN', null)}
                                    className="px-2.5 py-1 rounded-lg border border-stone-300 text-stone-700 hover:bg-stone-50 font-medium"
                                  >
                                    Set Citizen
                                  </button>
                                )
                              )}
                              {!isSelf && (
                                <button
                                  type="button"
                                  onClick={() => handleToggleUserStatus(u)}
                                  className="px-2.5 py-1 rounded-lg border border-stone-300 text-stone-700 hover:bg-stone-50 font-medium"
                                >
                                  {u.enabled ? 'Disable' : 'Enable'}
                                </button>
                              )}
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
                <PaginationBar pageData={usersPage} onPageChange={setUserPageNum} />
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

// --- PAGE 8: USER PROFILE & PASSWORD SETTINGS ---

function ProfilePage() {
  const { api, user, refreshUser } = useAuth();
  const [fullName, setFullName] = useState(user.fullName || '');
  const [phone, setPhone] = useState(user.phone || '');
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [banner, setBanner] = useState(null);

  const handleProfileSave = async (e) => {
    e.preventDefault();
    try {
      await api.updateMe({
        fullName: fullName.trim(),
        ...(phone.trim() ? { phone: phone.trim() } : {})
      });
      await refreshUser();
      setBanner({ type: 'success', message: 'Profile updated.' });
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  const handlePasswordSave = async (e) => {
    e.preventDefault();
    try {
      await api.changePassword({ currentPassword, newPassword });
      setCurrentPassword('');
      setNewPassword('');
      setBanner({ type: 'success', message: 'Password updated successfully.' });
    } catch (err) {
      setBanner({ type: 'error', message: err.message });
    }
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6 animate-fadeIn">
      <div>
        <h1 className="text-2xl font-bold text-stone-900">Account & Profile Settings</h1>
        <p className="text-sm text-stone-600 mt-0.5">
          Signed in as <strong>{user.email}</strong> ({user.role})
        </p>
      </div>

      {banner && <AlertBanner type={banner.type} message={banner.message} onClose={() => setBanner(null)} />}

      <form onSubmit={handleProfileSave} className="bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-4">
        <h2 className="text-base font-bold text-stone-900">Personal Details</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label className="block text-xs font-semibold text-stone-700 mb-1">Full Name *</label>
            <input
              type="text"
              required
              maxLength={150}
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              className="w-full px-3.5 py-2 rounded-xl border border-stone-300 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-stone-700 mb-1">Phone Number</label>
            <input
              type="tel"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              className="w-full px-3.5 py-2 rounded-xl border border-stone-300 text-sm"
            />
          </div>
        </div>
        <button
          type="submit"
          className="px-5 py-2.5 rounded-xl bg-teal-700 hover:bg-teal-800 text-white text-xs font-semibold"
        >
          Save Profile
        </button>
      </form>

      <form onSubmit={handlePasswordSave} className="bg-white rounded-2xl border border-stone-200 p-6 shadow-sm space-y-4">
        <h2 className="text-base font-bold text-stone-900">Change Password</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label className="block text-xs font-semibold text-stone-700 mb-1">Current Password *</label>
            <input
              type="password"
              required
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              className="w-full px-3.5 py-2 rounded-xl border border-stone-300 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-stone-700 mb-1">New Password * (8–72 chars)</label>
            <input
              type="password"
              required
              minLength={8}
              maxLength={72}
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              className="w-full px-3.5 py-2 rounded-xl border border-stone-300 text-sm"
            />
          </div>
        </div>
        <button
          type="submit"
          className="px-5 py-2.5 rounded-xl bg-stone-800 hover:bg-stone-900 text-white text-xs font-semibold"
        >
          Update Password
        </button>
      </form>
    </div>
  );
}

// --- ROOT APPLICATION SHELL WITH ROLE-BASED NAVIGATION & PROTECTED ROUTES ---

export default function App() {
  const [apiBaseUrl, setApiBaseUrl] = useState(
    () => localStorage.getItem('civicpulse_api_url') || DEFAULT_API_BASE
  );
  const [token, setToken] = useState(() => localStorage.getItem('civicpulse_token') || '');
  const [user, setUser] = useState(() => {
    try {
      const raw = localStorage.getItem('civicpulse_user');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });

  // Active route view: 'complaints' | 'report' | 'detail' | 'map' | 'analytics' | 'admin' | 'profile'
  const [route, setRoute] = useState('complaints');
  const [activeComplaintId, setActiveComplaintId] = useState(null);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  const handleLogout = useCallback(() => {
    localStorage.removeItem('civicpulse_token');
    localStorage.removeItem('civicpulse_user');
    setToken('');
    setUser(null);
    setRoute('complaints');
    setActiveComplaintId(null);
  }, []);

  const api = useMemo(
    () =>
      createCivicPulseClient(
        () => apiBaseUrl,
        () => token,
        handleLogout
      ),
    [apiBaseUrl, token, handleLogout]
  );

  const updateApiBaseUrl = (url) => {
    setApiBaseUrl(url);
    localStorage.setItem('civicpulse_api_url', url);
  };

  const completeAuth = (authResponse) => {
    localStorage.setItem('civicpulse_token', authResponse.accessToken);
    localStorage.setItem('civicpulse_user', JSON.stringify(authResponse.user));
    setToken(authResponse.accessToken);
    setUser(authResponse.user);
    setRoute('complaints');
  };

  const refreshUser = useCallback(async () => {
    if (!token) return;
    try {
      const fresh = await api.getMe();
      setUser(fresh);
      localStorage.setItem('civicpulse_user', JSON.stringify(fresh));
    } catch {
      // Handled by 401 interceptor if expired
    }
  }, [api, token]);

  useEffect(() => {
    if (token) refreshUser();
  }, [token, refreshUser]);

  const authValue = {
    api,
    user,
    token,
    apiBaseUrl,
    setApiBaseUrl: updateApiBaseUrl,
    completeAuth,
    logout: handleLogout,
    refreshUser
  };

  // Protected Route Gate
  if (!token || !user) {
    return (
      <AuthContext.Provider value={authValue}>
        <AuthPortal />
      </AuthContext.Provider>
    );
  }

  const isCitizen = user.role === 'CITIZEN';
  const isOfficer = user.role === 'DEPARTMENT_OFFICER';
  const isAdmin = user.role === 'ADMIN';

  // Strict Role-Based Navigation Items
  const navItems = [
    { id: 'complaints', label: isCitizen ? 'My Complaints' : 'Complaints', icon: FileText, allowed: true },
    { id: 'report', label: 'Report Issue', icon: PlusCircle, allowed: isCitizen },
    { id: 'map', label: 'Spatial Map', icon: MapIcon, allowed: isOfficer || isAdmin },
    { id: 'analytics', label: 'Analytics', icon: BarChart3, allowed: isOfficer || isAdmin },
    { id: 'admin', label: 'Administration', icon: Users, allowed: isAdmin },
    { id: 'profile', label: 'Profile', icon: User, allowed: true }
  ].filter((item) => item.allowed);

  const openComplaint = (id) => {
    setActiveComplaintId(id);
    setRoute('detail');
    setMobileMenuOpen(false);
  };

  return (
    <AuthContext.Provider value={authValue}>
      <style>{`
        @keyframes fadeIn {
          from { opacity: 0; transform: translateY(-6px); }
          to { opacity: 1; transform: translateY(0); }
        }
        .animate-fadeIn {
          animation: fadeIn 0.28s ease-out both;
        }
      `}</style>

      <div className="min-h-screen bg-[#f7f6f2] text-stone-800 flex flex-col">
        {/* Top Civic Navigation Bar */}
        <header className="sticky top-0 z-30 bg-white/95 backdrop-blur border-b border-stone-200/90">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
            <div
              onClick={() => setRoute('complaints')}
              className="flex items-center gap-3 cursor-pointer"
            >
              <div className="w-9 h-9 rounded-xl bg-teal-700 text-white flex items-center justify-center shadow-sm">
                <Building2 className="w-5 h-5" />
              </div>
              <div>
                <span className="font-bold text-lg text-stone-900 tracking-tight">CivicPulse</span>
                <span className="hidden sm:inline-block ml-2 text-[11px] font-semibold px-2 py-0.5 rounded-full bg-stone-100 text-stone-700 border border-stone-200">
                  {user.role === 'DEPARTMENT_OFFICER'
                    ? 'Department Officer'
                    : user.role === 'ADMIN'
                    ? 'Municipal Admin'
                    : 'Resident Portal'}
                </span>
              </div>
            </div>

            {/* Desktop Nav */}
            <nav className="hidden md:flex items-center gap-1">
              {navItems.map((item) => {
                const Icon = item.icon;
                const active =
                  route === item.id || (route === 'detail' && item.id === 'complaints');
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setRoute(item.id)}
                    className={`inline-flex items-center gap-2 px-3.5 py-2 rounded-xl text-sm font-semibold transition-colors ${
                      active
                        ? 'bg-teal-50 text-teal-800 border border-teal-200/80'
                        : 'text-stone-600 hover:text-stone-900 hover:bg-stone-100'
                    }`}
                  >
                    <Icon className="w-4 h-4" />
                    <span>{item.label}</span>
                  </button>
                );
              })}
            </nav>

            {/* User & Sign Out */}
            <div className="hidden md:flex items-center gap-3">
              <span className="text-xs font-medium text-stone-600">{user.fullName}</span>
              <button
                type="button"
                onClick={handleLogout}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl border border-stone-300 text-xs font-semibold text-stone-700 hover:bg-stone-100"
              >
                <LogOut className="w-3.5 h-3.5" /> Sign Out
              </button>
            </div>

            {/* Mobile Hamburger */}
            <button
              type="button"
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              className="md:hidden p-2 rounded-lg text-stone-700 hover:bg-stone-100"
            >
              {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
            </button>
          </div>

          {/* Mobile Drawer */}
          {mobileMenuOpen && (
            <div className="md:hidden border-t border-stone-200 bg-white px-4 py-3 space-y-1">
              {navItems.map((item) => {
                const Icon = item.icon;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => {
                      setRoute(item.id);
                      setMobileMenuOpen(false);
                    }}
                    className="w-full flex items-center gap-2.5 px-3 py-2.5 rounded-xl text-sm font-semibold text-stone-700 hover:bg-stone-100"
                  >
                    <Icon className="w-4 h-4 text-teal-700" />
                    <span>{item.label}</span>
                  </button>
                );
              })}
              <button
                type="button"
                onClick={handleLogout}
                className="w-full flex items-center gap-2.5 px-3 py-2.5 rounded-xl text-sm font-semibold text-rose-700 hover:bg-rose-50"
              >
                <LogOut className="w-4 h-4" /> Sign Out
              </button>
            </div>
          )}
        </header>

        {/* Main View Area (Enforcing Role Guards on Direct Route State) */}
        <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 py-7">
          {route === 'report' && isCitizen && (
            <ReportComplaintPage
              onCreated={(created) => openComplaint(created.id)}
              onCancel={() => setRoute('complaints')}
            />
          )}

          {route === 'detail' && activeComplaintId && (
            <ComplaintDetailPage
              complaintId={activeComplaintId}
              onBack={() => setRoute('complaints')}
              onOpenComplaint={openComplaint}
            />
          )}

          {route === 'map' && (isOfficer || isAdmin) && (
            <LocationsMapPage onOpenComplaint={openComplaint} />
          )}

          {route === 'analytics' && (isOfficer || isAdmin) && <AnalyticsPage />}

          {route === 'admin' && isAdmin && <AdminManagementPage />}

          {route === 'profile' && <ProfilePage />}

          {(route === 'complaints' ||
            (route === 'report' && !isCitizen) ||
            (route === 'map' && isCitizen) ||
            (route === 'analytics' && isCitizen) ||
            (route === 'admin' && !isAdmin)) && (
            <ComplaintListPage
              onOpenComplaint={openComplaint}
              onNavigateReport={() => setRoute('report')}
            />
          )}
        </main>

        <footer className="border-t border-stone-200/80 bg-white py-4 text-center text-xs text-stone-500">
          CivicPulse Municipal Services Portal • Connected to {apiBaseUrl}
        </footer>
      </div>
    </AuthContext.Provider>
  );
}