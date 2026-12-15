import {Component, OnInit} from '@angular/core';
import {Keyloack} from '../services/keyloack';

@Component({
  selector: 'app-auth',
  imports: [],
  templateUrl: './auth.html',
  styleUrl: './auth.css',
})
export class Auth implements OnInit{
  constructor(private serviceAuth:Keyloack) {

  }


  async ngOnInit(): Promise<any> {
        await this.serviceAuth.init()
        await this.serviceAuth.login()
    }
}
