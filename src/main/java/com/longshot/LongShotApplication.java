package com.longshot;

import com.longshot.config.GameProperties;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.theme.Theme;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Long Shot: DKU Edition - an unofficial, student-made daily trivia game about Duke Kunshan University.
 * Seven prompts a day, 25 seconds each; the rarer your (valid) answer, the more points it scores.
 * Not affiliated with or endorsed by Duke Kunshan University.
 */
@SpringBootApplication
@EnableConfigurationProperties(GameProperties.class)
@Theme(value = "long-shot", variant = Lumo.DARK)
@Meta(name = "description", content = "Unofficial student-made daily DKU trivia game: rare answers score more")
public class LongShotApplication implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(LongShotApplication.class, args);
    }
}
