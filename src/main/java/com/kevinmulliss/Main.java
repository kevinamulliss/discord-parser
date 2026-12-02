package com.kevinmulliss;

import com.kevinmulliss.models.Dictionary;
import com.kevinmulliss.models.Message;
import com.kevinmulliss.services.Analyzer;
import com.kevinmulliss.services.DiscordParser;
import com.kevinmulliss.services.LineParser;
import com.kevinmulliss.services.Parser;

import java.io.FileNotFoundException;
import java.util.List;
import java.util.stream.Collectors;

public class Main {

    private static String INPUT_FILE = "C:\\Users\\stabb\\IdeaProjects\\discord-parser\\test_data\\2026ocdou.txt";
    private static String WORD_COUNTS = "C:\\Users\\stabb\\IdeaProjects\\discord-parser\\test_data\\word_freq.csv";


    public static void main(String[] args) {
        try {
            Parser parser = new LineParser();

            List<Message> messages = parser.parse(INPUT_FILE);
            List<Message> currentYearMessages = messages.stream()
                .filter((Message message) ->  {
                    return message.getTimestamp().getYear() == 126;
                })
                .toList();
            System.out.println(currentYearMessages.size());
            // overall stats
            // 1. message count + rank
//            Analyzer.messageShare(currentYearMessages);
            // 2. peak hour
//            Analyzer.peakHour(currentYearMessages);
            // 3. signature word you use more often than anyone else
//            Analyzer.signatureWord(currentYearMessages);
            // 4. conversation starter (abstract, figure it out)
//            Analyzer.conversationStarter(currentYearMessages);
            // 5. lover/hater (person who replies most and least after you)
            Analyzer.loverHater(currentYearMessages);
            // 6. average words per message, shortest message, longest message
            // 7. streak (starting and ending dates included)
            // 8. chat killer

            // 9. new words said for the first time ever by YOU

            // archetype ideas
            // --novelist: longest average message count
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }
    }
}


/*
name      lasts                 true lasts            perfect lasts         accuracy
author: Blake		blake firsts: 1000
author: Joey		blake firsts: 944
author: Conner		blake firsts: 383
author: Gehrig		blake firsts: 270
author: Dayton		blake firsts: 260
author: Stephen		blake firsts: 252
author: Kevin		blake firsts: 244
author: William		blake firsts: 123
author: Tim		    blake firsts: 44
author: Josh		blake firsts: 33
author: Sam		    blake firsts: 12
author: Jace		blake firsts: 9
author: Aidan		blake firsts: 3
author: Kaung		blake firsts: 2










 */