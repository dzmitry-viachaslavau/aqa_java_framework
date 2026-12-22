package ui.support;

import pages.LoginPage;
import pages.RegisterPage;
import ui.BaseUITest;

public class RegisterTest extends BaseUITest {

  void customerCanLoginAndLogoutTest() {
    LoginPage loginPage = new LoginPage().open();
    RegisterPage registerPage = loginPage.proceedToRegister();
    registerPage.




    //AccountPage accountPage = new LoginPage()
    //        .open()
  }
}
