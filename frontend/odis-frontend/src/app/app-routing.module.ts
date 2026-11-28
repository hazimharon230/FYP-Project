import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { LoginComponent } from './components/login/login';
import { RegisterComponent } from './components/register/register';
import { AdminUsersComponent } from './components/admin-users/admin-users';
import { ApplicationFormComponent } from './components/application-form/application-form';
import { CheckStatusComponent } from './components/check-status/check-status.component';
import { ReviewerDashboardComponent } from './components/reviewer-dashboard/reviewer-dashboard';

export const routes: Routes = [
  { path: '', redirectTo: '/login', pathMatch: 'full' },
  { path: 'login', component: LoginComponent, title: 'Sign In - UUM ODIS' },
  { path: 'register', component: RegisterComponent, title: 'Register User - UUM ODIS' },
  { path: 'apply', component: ApplicationFormComponent, title: 'Borang Permohonan - UUM ODIS' },
  { path: 'status', component: CheckStatusComponent, title: 'Check Application Status - UUM ODIS' },
  { path: 'review', component: ReviewerDashboardComponent, title: 'Portal Semakan - UUM ODIS' },
  { path: 'admin/users', component: AdminUsersComponent, title: 'Admin Panel - UUM ODIS' },
  { path: '**', redirectTo: '/login' }
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule {}
