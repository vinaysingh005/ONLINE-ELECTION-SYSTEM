import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import ProtectedRoute from './components/ProtectedRoute';
import DashboardLayout from './layouts/DashboardLayout';

import LandingPage from './pages/LandingPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import ResetPasswordPage from './pages/ResetPasswordPage';

import AdminDashboardPage from './pages/admin/AdminDashboardPage';
import AdminElectionsPage from './pages/admin/AdminElectionsPage';
import AdminCandidatesPage from './pages/admin/AdminCandidatesPage';
import AdminVotersPage from './pages/admin/AdminVotersPage';
import AdminResultsPage from './pages/admin/AdminResultsPage';
import AdminReportsPage from './pages/admin/AdminReportsPage';
import AdminAuditLogsPage from './pages/admin/AdminAuditLogsPage';

import VoterDashboardPage from './pages/voter/VoterDashboardPage';
import VoterElectionsPage from './pages/voter/VoterElectionsPage';
import VotingBoothPage from './pages/voter/VotingBoothPage';
import VoterHistoryPage from './pages/voter/VoterHistoryPage';
import VoterResultsPage from './pages/voter/VoterResultsPage';
import VoterProfilePage from './pages/voter/VoterProfilePage';

export default function App() {
  return (
    <BrowserRouter>
      <ToastProvider>
        <AuthProvider>
          <Routes>
            {/* Public */}
            <Route path="/" element={<LandingPage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
            <Route path="/reset-password" element={<ResetPasswordPage />} />

            {/* Admin Portal */}
            <Route
              path="/admin"
              element={
                <ProtectedRoute requiredRole="ROLE_ADMIN">
                  <DashboardLayout mode="admin" />
                </ProtectedRoute>
              }
            >
              <Route index element={<AdminDashboardPage />} />
              <Route path="elections" element={<AdminElectionsPage />} />
              <Route path="candidates" element={<AdminCandidatesPage />} />
              <Route path="voters" element={<AdminVotersPage />} />
              <Route path="results" element={<AdminResultsPage />} />
              <Route path="reports" element={<AdminReportsPage />} />
              <Route path="audit-logs" element={<AdminAuditLogsPage />} />
            </Route>

            {/* Voter Portal */}
            <Route
              path="/voter"
              element={
                <ProtectedRoute requiredRole="ROLE_VOTER">
                  <DashboardLayout mode="voter" />
                </ProtectedRoute>
              }
            >
              <Route index element={<VoterDashboardPage />} />
              <Route path="elections" element={<VoterElectionsPage />} />
              <Route path="vote/:electionId" element={<VotingBoothPage />} />
              <Route path="history" element={<VoterHistoryPage />} />
              <Route path="results" element={<VoterResultsPage />} />
              <Route path="profile" element={<VoterProfilePage />} />
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </AuthProvider>
      </ToastProvider>
    </BrowserRouter>
  );
}
