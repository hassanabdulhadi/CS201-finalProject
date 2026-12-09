package com.longshot.views;

import com.longshot.game.GameException;
import com.longshot.service.PlayerService;
import com.longshot.views.components.Ui;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("register")
@PageTitle("Create account | Long Shot: DKU Edition")
@AnonymousAllowed
public class RegisterView extends Div {

    public RegisterView(PlayerService players) {
        addClassName("auth-page");
        Div card = new Div();
        card.addClassName("auth-card");
        H1 title = new H1("LONG SHOT");
        H2 sub = new H2("Create your account");

        TextField username = new TextField("Username");
        username.setHelperText("3-20 letters, digits or _");
        username.setMaxLength(20);
        TextField display = new TextField("Display name (shown on leaderboards)");
        display.setMaxLength(40);
        PasswordField password = new PasswordField("Password");
        password.setHelperText("At least 8 characters, with a letter and a digit");
        PasswordField confirm = new PasswordField("Confirm password");
        Paragraph privacy = new Paragraph("Use a nickname - please do not enter private information. Passwords are stored as BCrypt hashes.");
        privacy.addClassName("auth-note");

        Button create = new Button("Create account", e -> {
            if (!password.getValue().equals(confirm.getValue())) {
                Ui.error("Passwords do not match.");
                return;
            }
            try {
                players.register(username.getValue(), display.getValue(), password.getValue());
                Ui.success("Account created - log in to play!");
                getUI().ifPresent(ui -> ui.navigate(LoginView.class));
            } catch (GameException ex) {
                Ui.error(ex.getMessage());
            }
        });
        create.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        create.addClickShortcut(Key.ENTER);
        create.setWidthFull();

        Paragraph back = new Paragraph("Already registered? ");
        back.add(new RouterLink("Log in", LoginView.class));
        back.addClassName("auth-switch");
        Div form = new Div(username, display, password, confirm, privacy, create);
        form.addClassName("auth-form");
        card.add(com.longshot.views.components.Ui.logoMark(), title, sub, form, back);
        add(com.longshot.views.components.Ui.ambient(), card);
    }
}
