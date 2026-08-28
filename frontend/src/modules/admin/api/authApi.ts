import { apiRequest } from '../../shared/api/httpClient';
import type { LoginResponse, MeResponse } from '../../shared/types/domain';

export function login(email: string, password: string): Promise<LoginResponse> {
  return apiRequest<LoginResponse>('/auth/login', { method: 'POST', body: JSON.stringify({ email, password }) });
}
export function verifyTwoFactor(challengeId: string, code: string): Promise<LoginResponse> {
  return apiRequest<LoginResponse>('/auth/2fa/verify', { method: 'POST', body: JSON.stringify({ challengeId, code }) });
}
export function resendTwoFactor(challengeId: string): Promise<{ message: string }> {
  return apiRequest('/auth/2fa/resend', { method: 'POST', body: JSON.stringify({ challengeId }) });
}
export function forgotPassword(email: string): Promise<{ message: string }> {
  return apiRequest('/auth/forgot-password', { method: 'POST', body: JSON.stringify({ email }) });
}
export function resetPassword(token: string, newPassword: string, confirmPassword: string): Promise<{ message: string }> {
  return apiRequest('/auth/reset-password', { method: 'POST', body: JSON.stringify({ token, newPassword, confirmPassword }) });
}
export function acceptInvitation(token: string, password: string, confirmPassword: string): Promise<{ message: string }> {
  return apiRequest('/auth/invitations/accept', { method: 'POST', body: JSON.stringify({ token, password, confirmPassword }) });
}
export function getMe(onUnauthorized?: () => void): Promise<MeResponse> {
  return apiRequest('/admin/me', {}, { onUnauthorized });
}
export function changePassword(currentPassword: string, newPassword: string, confirmPassword: string, onUnauthorized?: () => void): Promise<{ message: string }> {
  return apiRequest('/admin/me/password', { method: 'POST', body: JSON.stringify({ currentPassword, newPassword, confirmPassword }) }, { onUnauthorized });
}
export function logout(onUnauthorized?: () => void): Promise<{ message: string }> {
  return apiRequest('/auth/logout', { method: 'POST' }, { onUnauthorized });
}
