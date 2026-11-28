import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { HttpClientModule } from '@angular/common/http';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';

import { AppRoutingModule } from './app-routing.module';
import { App } from './app';
import { SidebarComponent } from './components/sidebar/sidebar';
import { LoginComponent } from './components/login/login';
import { RegisterComponent } from './components/register/register';
import { AdminUsersComponent } from './components/admin-users/admin-users';

@NgModule({
  declarations: [],
  imports: [
    BrowserModule,
    HttpClientModule,
    FormsModule,
    ReactiveFormsModule,
    AppRoutingModule,
    App,
    SidebarComponent,
    LoginComponent,
    RegisterComponent,
    AdminUsersComponent
  ],
  providers: [],
  bootstrap: [App]
})
export class AppModule {}
