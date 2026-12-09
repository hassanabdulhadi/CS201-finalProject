package com.longshot.views;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("login")
@PageTitle("Log in | Long Shot: DKU Edition")
@AnonymousAllowed
public class LoginView extends Div implements BeforeEnterObserver {

    private final LoginForm form = new LoginForm();

    public LoginView() {
        addClassName("auth-page");
        Div card = new Div();
        card.addClassName("auth-card");
        H1 title = new H1("LONG SHOT");
        Span mark = com.longshot.views.components.Ui.logoMark();
        Span ed = new Span("DKU Edition");
        ed.addClassName("edition");
        Paragraph tag = new Paragraph("7 prompts a day. 25 seconds each. The rarer your answer, the higher your score.");
        Span unofficial = new Span("Unofficial student project · not affiliated with DKU");
        unofficial.addClassName("unofficial-chip");
        Div brand = new Div(mark, title, ed, tag, unofficial);
        brand.addClassName("auth-brand");

        form.setAction("login");
        form.setForgotPasswordButtonVisible(false);
        LoginI18n i18n = LoginI18n.createDefault();
        i18n.getForm().setTitle("Log in");
        i18n.getErrorMessage().setTitle("Login failed");
        i18n.getErrorMessage().setMessage("Check your username and password and try again.");
        form.setI18n(i18n);

        Paragraph reg = new Paragraph("New here? ");
        reg.add(new RouterLink("Create an account", RegisterView.class));
        reg.addClassName("auth-switch");
        card.add(brand, form, reg);
        add(com.longshot.views.components.Ui.ambient(), card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (event.getLocation().getQueryParameters().getParameters().containsKey("error")) {
            form.setError(true);
        }
    }
}
