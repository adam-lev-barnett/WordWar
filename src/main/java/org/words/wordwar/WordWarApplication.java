package org.words.wordwar;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.words.wordwar.mechanics.dictionary.Dictionary;

@SpringBootApplication
public class WordWarApplication {

    public static void main(String[] args) {
        SpringApplication.run(WordWarApplication.class, args);
    }

    /** Loads the word list at startup: using Dictionary for the first time reads the file. */
    @Bean
    ApplicationRunner loadDictionary() {
        return args -> Dictionary.INSTANCE.validateWord("AT");
    }

}
