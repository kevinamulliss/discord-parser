package com.kevinmulliss.services;

import com.kevinmulliss.models.Author;
import com.kevinmulliss.models.Dictionary;
import com.kevinmulliss.models.LineAuthor;
import com.kevinmulliss.models.Message;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.BreakIterator;
import java.text.DecimalFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.*;

public class Analyzer {

    public static void messageCount(List<Message> messages, String word) {
        Map<Author, Integer> wordCount = new HashMap<Author, Integer>();
        Map<Author, Integer> messageCount = new HashMap<Author, Integer>();
        double totalMessageCount = 0;

        for (int i = 0; i < messages.size(); i++) {
            Message message = messages.get(i);
//        for (Message message : messages) {
            int multiTokenCheck = 0;
            int singleTokenCheck = 0;

            for (String token : Analyzer.getWords(message.getContent())) {
                if (token.toLowerCase().equals(word.toLowerCase())) {
                    singleTokenCheck++;
                }
            }
            if (message.getContent().toLowerCase().contains(word.toLowerCase())) {
                int firstMessageIndex = i - 10;
                int lastMessageIndex = i + 10;
                if (firstMessageIndex < 0) {
                    firstMessageIndex = 0;
                }
                if (lastMessageIndex > (messages.size() - 1)) {
                    lastMessageIndex = messages.size() - 1;
                }
                System.out.println(messages.get(i).getTimestamp().toString());
                for (int j = firstMessageIndex; j < lastMessageIndex; j++) {
                    System.out.println(messages.get(j).getAuthor().getName() + ": " + messages.get(j).getContent());
                }
                System.out.println("-------------------------");
                totalMessageCount++;
                if (wordCount.containsKey(message.getAuthor())) {
                    wordCount.put(message.getAuthor(), wordCount.get(message.getAuthor()) + 1);
                } else {
                    wordCount.put(message.getAuthor(), 1);
                }
            }

            if (messageCount.containsKey(message.getAuthor())) {
                messageCount.put(message.getAuthor(), messageCount.get(message.getAuthor()) + 1);
            } else {
                messageCount.put(message.getAuthor(), 1);
            }
        }

        Map<Author, Integer> sortedWordCount = Analyzer.sortByValue(wordCount);
        Map<Author, Integer> sortedMessageCount = Analyzer.sortByValue(messageCount);

        System.out.println("word: " + word + "(used " + totalMessageCount + "  times)");
        DecimalFormat df = new DecimalFormat("###.###");
        System.out.printf("%-22s%-22s%-22s%-22s\n","name","count","percent of uses", "percent of user messages");
        for (Author author : sortedWordCount.keySet()) {
            double percentWord = (double) sortedWordCount.get(author) / totalMessageCount * 100.0;
            double percentOwn = (double) sortedWordCount.get(author) / (double) sortedMessageCount.get(author) * 100.0;

            System.out.printf("%-22s%-22s%-22s%-22s\n", author.getName(), sortedWordCount.get(author), df.format(percentWord), df.format(percentOwn));

        }

        System.out.println("---------------------------------------");
    }

    private static Map<Author, Integer> sortByValue(Map<Author, Integer> map) {
        List<Map.Entry<Author, Integer>> list = new ArrayList<>(map.entrySet());
        list.sort(Map.Entry.<Author, Integer>comparingByValue().reversed());

        Map<Author, Integer> result = new LinkedHashMap<>();
        for (Map.Entry<Author, Integer> entry : list) {
            result.put(entry.getKey(), entry.getValue());
        }

        return result;
    }

    private static Map<Integer, Integer> sortIntegerMapByValue(Map<Integer, Integer> map) {
        List<Map.Entry<Integer, Integer>> list = new ArrayList<>(map.entrySet());
        list.sort(Map.Entry.<Integer, Integer>comparingByValue().reversed());

        Map<Integer, Integer> result = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> entry : list) {
            result.put(entry.getKey(), entry.getValue());
        }

        return result;
    }

    public static void printAuthorMessages(List<Message> messages, String username) {
        for (Message message : messages) {
            if (message.getAuthor().getName().equals(username)) {
                System.out.println(message.getAuthor().getName() + ":\t" + message.getContent());
            }
        }
    }

    public static void messageShare(List<Message> messages) {
        Map<Author, Integer> messageCounts = new HashMap<Author, Integer>();
        int messageCount = 0;
        for (Message message : messages) {
            messageCount++;
            if (messageCounts.containsKey(message.getAuthor())) {
                messageCounts.put(message.getAuthor(), messageCounts.get(message.getAuthor()) + 1);
            } else {
                messageCounts.put(message.getAuthor(), 1);
            }
        }
        DecimalFormat df = new DecimalFormat("###.###");
        System.out.printf("%-22s%-22s%-22s\n","name","messages/total","percent");
        for (Author author : messageCounts.keySet()) {
            double percentWord = (double) messageCounts.get(author) / (double) messageCount * 100.0;
            System.out.printf("%-22s%-22s%-22s\n", author.getName(), messageCounts.get(author) + "/" + messageCount, df.format(percentWord));
        }
        System.out.println("---------------------");
    }

    public static void wordCheck(List<Message> messages, Dictionary dictionary, int n) {
//        Dictionary aidsDictionary = new Dictionary("aids");
        int count = 0;
        for (Message message : messages) {
            for (String token : Analyzer.getWords(message.getContent())) {
                count++;
                if (dictionary.containsWord(token)) {
                    dictionary.countWord(token);
                }
            }
        }
        Analyzer.printUses(dictionary, n, count);
//        Analyzer.printUses(aidsDictionary, n, count);
    }

    public static void peakHour(List<Message> messages) {
        // hash map maps users to a map of their messages per hour
        // key is author, value is map of Integer (hour outputted by Date.getHour) to Integer (count)
        Map<Author, Map<Integer, Integer>> userMessagesByHour = new HashMap<Author, Map<Integer, Integer>>();
        for (Message message : messages) {
            // if we've not yet seen this author, create a count map for them
            if (!userMessagesByHour.containsKey(message.getAuthor())) {
                userMessagesByHour.put(message.getAuthor(), new HashMap<Integer, Integer>());
            }
            // get users messageByHour map since we know it exists now
            Map<Integer, Integer> messagesByHour = userMessagesByHour.get(message.getAuthor());
            // update count and store everything
            int currentCount = messagesByHour.getOrDefault(message.getTimestamp().getHours(), 0);
            messagesByHour.put(message.getTimestamp().getHours(), currentCount + 1);
            userMessagesByHour.put(message.getAuthor(), messagesByHour);
        }
        for (Author author : userMessagesByHour.keySet()) {
            System.out.println(author.getName() + "------------");
            Map<Integer, Integer> messagesByHour = userMessagesByHour.get(author);
            int peakHour = 0;
            int peakCount = 0;
            for (int hour : messagesByHour.keySet()) {
                if (messagesByHour.get(hour) > peakCount) {
                    peakCount = messagesByHour.get(hour);
                    peakHour = hour;
                }
                System.out.println("hour: " + Analyzer.prettyHour(hour) + "-- count: " + messagesByHour.get(hour));
            }
            System.out.println("peak hour: " + Analyzer.prettyHour(peakHour) + "-- count: " + peakCount);
            System.out.println("-----------");
        }
    }

    private static String prettyHour(int hour) {
        switch(hour) {
            case 0:
                return "midnight";
            case 1:
                return "1am";
            case 2:
                return "2am";
            case 3:
                return "3am";
            case 4:
                return "4am";
            case 5:
                return "5am";
            case 6:
                return "6am";
            case 7:
                return "7am";
            case 8:
                return "8am";
            case 9:
                return "9am";
            case 10:
                return "10am";
            case 11:
                return "11am";
            case 12:
                return "noon";
            case 13:
                return "1pm";
            case 14:
                return "2pm";
            case 15:
                return "3pm";
            case 16:
                return "4pm";
            case 17:
                return "5pm";
            case 18:
                return "6pm";
            case 19:
                return "7pm";
            case 20:
                return "8pm";
            case 21:
                return "9pm";
            case 22:
                return "10pm";
            case 23:
                return "11pm";
            default:
                return "unknown";

        }
    }

    public static void signatureWord(List<Message> messages) {
        final double A0 = 500.0;   // smoothing strength
        final int MIN_COUNT = 10;  // ignore words a person has barely used
        final int TOP_N = 5;       // signature words to print per person

        Map<Author, Integer> totalWordsByAuthor = new HashMap<Author, Integer>();
        Map<Author, Map<String, Integer>> wordCountsPerAuthor = new HashMap<Author, Map<String, Integer>>();
        Map<String, Integer> chatCountsByWord = new HashMap<String, Integer>();
        int chatTotal = 0;

// count words per author and across the chat
        for (Message message : messages) {
            Author author = message.getAuthor();
            String[] tokens = message.getContent().split("\\s+");

            for (String token : tokens) {
                String lower = token.toLowerCase();

                // skip links and @mentions
                if (lower.startsWith("http") || lower.startsWith("<@") || lower.startsWith("@")) {
                    continue;
                }

                String word = lower.replaceAll("[\\p{Punct}\u2018\u2019\u201C\u201D\u2026]", "");
                if (word.isEmpty()) {
                    continue;
                }

                Map<String, Integer> authorCounts = wordCountsPerAuthor.get(author);
                if (authorCounts == null) {
                    authorCounts = new HashMap<String, Integer>();
                    wordCountsPerAuthor.put(author, authorCounts);
                }

                authorCounts.put(word, authorCounts.getOrDefault(word, 0) + 1);
                totalWordsByAuthor.put(author, totalWordsByAuthor.getOrDefault(author, 0) + 1);
                chatCountsByWord.put(word, chatCountsByWord.getOrDefault(word, 0) + 1);
                chatTotal++;
            }
        }

// score each author's words and print the top ones
        for (Author author : totalWordsByAuthor.keySet()) {
            int totalCount = totalWordsByAuthor.get(author);
            int otherTotal = chatTotal - totalCount;

            Map<String, Double> scores = new HashMap<String, Double>();
            Map<String, Double> timesMores = new HashMap<String, Double>();

            for (Map.Entry<String, Integer> entry : wordCountsPerAuthor.get(author).entrySet()) {
                String word = entry.getKey();
                int wordCount = entry.getValue();

                if (wordCount < MIN_COUNT) {
                    continue;
                }

                int chatWordCount = chatCountsByWord.get(word);
                int otherWordCount = chatWordCount - wordCount;
                double a = A0 * chatWordCount / chatTotal;

                double mine = Math.log((wordCount + a) / (totalCount + A0 - wordCount - a));
                double theirs = Math.log((otherWordCount + a) / (otherTotal + A0 - otherWordCount - a));
                double variance = 1.0 / (wordCount + a) + 1.0 / (otherWordCount + a);
                double score = (mine - theirs) / Math.sqrt(variance);
                double timesMore = ((double) wordCount / totalCount) / ((double) otherWordCount / otherTotal);

                scores.put(word, score);
                timesMores.put(word, timesMore);
            }

            List<Map.Entry<String, Double>> ranked = new ArrayList<Map.Entry<String, Double>>(scores.entrySet());

            // sort highest score first
            Collections.sort(ranked, Collections.reverseOrder(Map.Entry.<String, Double>comparingByValue()));

            System.out.println(author.getName() + ":");
            if (ranked.isEmpty()) {
                System.out.println("  no word used " + MIN_COUNT + "+ times");
            }
            for (int i = 0; i < Math.min(TOP_N, ranked.size()); i++) {
                Map.Entry<String, Double> result = ranked.get(i);
                System.out.println("  " + (i + 1) + ". " + result.getKey() + " (score " + result.getValue() + "), times more: " + timesMores.get(result.getKey()));
            }
        }
    }

    public static void conversationStarter(List<Message> messages) {
        Map<Author, Integer> conversationsStarted = new HashMap<Author, Integer>();
        Map<Author, List<String>> conversationStartingMessages = new HashMap<Author, List<String>>();
        int messagesRequiredAfter = 5;
        for (int i = 1; i < messages.size() - messagesRequiredAfter; i++) {
            Message previousMessage = messages.get(i - 1);
            Message currentMessage = messages.get(i);
            Instant timeOfPreviousMessage = previousMessage.getTimestamp().toInstant();
            Instant timeOfCurrentMessage = currentMessage.getTimestamp().toInstant();
            long minutesSincePreviousMessage = Duration.between(timeOfPreviousMessage, timeOfCurrentMessage).toMinutes();
            // move on if last message wasn't at least two hours ago
            if (minutesSincePreviousMessage < 120) {
                continue;
            }
            // check next n messages
            boolean isConversation = true;
            for (int j = 1; j <= messagesRequiredAfter; j++) {
                Message nextMessage = messages.get(i + j);
                Instant timeOfNextMessage = nextMessage.getTimestamp().toInstant();
                long minutesUntilNextMessage = Duration.between(timeOfCurrentMessage, timeOfNextMessage).toMinutes();
                if (minutesUntilNextMessage > 5) {
                    isConversation = false;
                    break;
                }
            }

            if (isConversation) {
                int conversationCountForAuthor = conversationsStarted.getOrDefault(currentMessage.getAuthor(), 0);
                conversationsStarted.put(currentMessage.getAuthor(), conversationCountForAuthor + 1);
                List<String> conversationStartingMessagesForAuthor = conversationStartingMessages.getOrDefault(currentMessage.getAuthor(), new ArrayList<String>());
                conversationStartingMessagesForAuthor.add(currentMessage.getContent());
                conversationStartingMessages.put(currentMessage.getAuthor(), conversationStartingMessagesForAuthor);
            }
        }
        System.out.println(conversationsStarted);
    }

    private static void printUses(Dictionary dictionary, int n, int count) {
        Map<String, Integer> sortedDictionaryCounts = dictionary.sorted();
        DecimalFormat df = new DecimalFormat("###.###");
        System.out.println("Top " + n + " most used words in " + dictionary.getName() + " dictionary:");
        System.out.printf("%-22s%-22s%-22s%-22s\n","word","uses","% of dict words used", "% of all words used");
        int i = 1;
        for (String word : sortedDictionaryCounts.keySet()) {
            double percentDict = (double) sortedDictionaryCounts.get(word) / (double) dictionary.getTotalCount() * 100.0;
            double percentAll = (double) sortedDictionaryCounts.get(word) / (double) count * 100.0;
            System.out.printf("%-22s%-22s%-22s%-22s\n", i + ". " + word, sortedDictionaryCounts.get(word), df.format(percentDict), df.format(percentAll));

            i++;
            if (i > n) {
                break;
            }
        }

        System.out.println("-------------------");
    }

    public static void loverHater(List<Message> messages) {
        Map<Author, Map<Author, Integer>> responders = new HashMap<Author, Map<Author, Integer>>();
        for (int i = 0; i < messages.size() - 2; i++) {
            Author currentAuthor = messages.get(i).getAuthor();
            Author nextAuthor = messages.get(i + 1).getAuthor();
            Map<Author, Integer> respondersForAuthor = responders.getOrDefault(currentAuthor, new HashMap<Author, Integer>());
            int currentResponses = respondersForAuthor.getOrDefault(nextAuthor, 0);
            respondersForAuthor.put(nextAuthor, currentResponses + 1);
            responders.put(currentAuthor, respondersForAuthor);
        }
        System.out.println(responders);
    }

    public static void blazeCheck(List<Message> messages) {
        Map<Author, Integer> blazeCounts = new HashMap<Author, Integer>();
        Map<Author, Integer> trueBlazeCounts = new HashMap<Author, Integer>();
        Map<Author, Integer> perfectBlazeCounts = new HashMap<Author, Integer>();

        double blazeCount = 0;
        double trueBlazeCount = 0;
        double perfectBlazeCount = 0;

        for (Message message : messages) {
            boolean blazeCheck = message.getContent().toLowerCase().contains("blaze");
            boolean timeCheck = message.getTimestamp().getHours() == 16 && message.getTimestamp().getMinutes() == 20;
            if (blazeCheck) {
                blazeCounts.merge(message.getAuthor(), 1, Integer::sum);
                blazeCount++;
            }

            if (timeCheck) {
                trueBlazeCounts.merge(message.getAuthor(), 1, Integer::sum);
                trueBlazeCount++;
            }

            if (blazeCheck && timeCheck) {
                perfectBlazeCounts.merge(message.getAuthor(), 1, Integer::sum);
                perfectBlazeCount++;
            }
        }

        Map<Author, Integer> sortedBlazes = Analyzer.sortByValue(blazeCounts);
        Map<Author, Integer> sortedTrueBlazes = Analyzer.sortByValue(trueBlazeCounts);
        Map<Author, Integer> sortedPerfectBlazes = Analyzer.sortByValue(perfectBlazeCounts);

        DecimalFormat df = new DecimalFormat("00.00");
        System.out.println("Blaze Stats:");
        System.out.printf("%-10s%-22s%-22s%-22s%-22s\n","name","blazes","true blazes", "perfect blazes", "accuracy");
        for (Author author : sortedBlazes.keySet()) {
            double authorBlazes = sortedBlazes.getOrDefault(author, 0);
            double authorTrueBlazes = sortedTrueBlazes.getOrDefault(author, 0);
            double authorPerfectBlazes = sortedPerfectBlazes.getOrDefault(author, 0);
            double percentBlaze = authorBlazes / blazeCount * 100.0;
            double percentTrueBlaze = authorTrueBlazes / trueBlazeCount * 100.0;
            double percentPerfectBlaze = authorPerfectBlazes / perfectBlazeCount * 100.0;
            double percentAccurate = authorPerfectBlazes / authorBlazes * 100.0;
            System.out.printf("%-10s%4s/%s (%s%%)\t%4s/%s (%s%%)\t%4s/%s (%s%%)\t%4s/%s (%s%%)\t\n",
                    author.getName(),
                    (int) authorBlazes, (int) blazeCount, df.format(percentBlaze),
                    (int) authorTrueBlazes, (int) trueBlazeCount, df.format(percentTrueBlaze),
                    (int) authorPerfectBlazes, (int) perfectBlazeCount, df.format(percentPerfectBlaze),
                    (int) authorPerfectBlazes, (int) authorBlazes, df.format(percentAccurate));
        }
    }

    public static void lastCheck(List<Message> messages) {
        // keep track of what day we're looking at
        int currentDate = messages.get(0).getTimestamp().getDate();

        // how many times each person has said first
        Map<Author, Integer> firsts = new HashMap<Author, Integer>();
        // how many times someone actually got the first message
        Map<Author, Integer> trueFirsts = new HashMap<Author, Integer>();
        // how many times someone go the first message with the text "first" in the message
        Map<Author, Integer> perfectFirsts = new HashMap<Author, Integer>();

        double firstCount = 0;
        double trueFirstCount = 0;
        double perfectFirstCount = 0;

        // first message in chat a true first, but not be a perfect first or contain first text
        trueFirsts.put(messages.get(0).getAuthor(), 1);
        trueFirstCount++;
        if (messages.get(0).getContent().contains("last")) {
            firsts.put(messages.get(0).getAuthor(), 1);
            perfectFirsts.put(messages.get(0).getAuthor(), 1);
            firstCount++;
            perfectFirstCount++;
        }

        List<Message> reversedMessages = new ArrayList<Message>(messages);
        Collections.reverse(reversedMessages);
        for (Message message : reversedMessages) {
            // save off whether this message contained first at all
            boolean saidFirst = message.getContent().toLowerCase().contains("last");
            if (saidFirst) {
                firsts.merge(message.getAuthor(), 1, Integer::sum);
                firstCount++;
            }
            // if we have a new day, we have a true first
            if (message.getTimestamp().getDate() != currentDate) {
                // track that we've moved on to a new day
                currentDate = message.getTimestamp().getDate();
                // increment or store true first
                trueFirsts.merge(message.getAuthor(), 1, Integer::sum);
                trueFirstCount++;
                // if they actually said first, then its a perfect first as well
                if (saidFirst) {
                    perfectFirsts.merge(message.getAuthor(), 1, Integer::sum);
                    perfectFirstCount++;
                }
            }
        }

        Map<Author, Integer> sortedFirsts = Analyzer.sortByValue(firsts);
        Map<Author, Integer> sortedTrueFirsts = Analyzer.sortByValue(trueFirsts);
        Map<Author, Integer> sortedPerfectFirsts = Analyzer.sortByValue(perfectFirsts);

        DecimalFormat df = new DecimalFormat("00.00");
        System.out.println("Last Stats:");
        System.out.printf("%-10s%-22s%-22s%-22s%-22s\n","name","lasts","true lasts", "perfect lasts", "accuracy");
        for (Author author : sortedFirsts.keySet()) {
            double authorFirsts = sortedFirsts.getOrDefault(author, 0);
            double authorTrueFirsts = sortedTrueFirsts.getOrDefault(author, 0);
            double authorPerfectFirsts = sortedPerfectFirsts.getOrDefault(author, 0);
            double percentFirst = authorFirsts / firstCount * 100.0;
            double percentTrueFirst = authorTrueFirsts / trueFirstCount * 100.0;
            double percentPerfectFirst = authorPerfectFirsts / perfectFirstCount * 100.0;
            double percentAccurate = authorPerfectFirsts / authorFirsts * 100.0;
            String firstString = authorFirsts + "/" + firstCount + " (" + df.format(percentFirst) + ")";
            String trueFirstString = authorTrueFirsts + "/" + trueFirstCount + " (" + df.format(percentTrueFirst) + ")";
            String perfectFirstString = authorPerfectFirsts + "/" + perfectFirstCount + " (" + df.format(percentPerfectFirst) + ")";
            String accurateString = authorTrueFirsts + "/" + authorFirsts + " (" + df.format(percentAccurate) + ")";
            System.out.printf("%-10s%4s/%s (%s%%)\t%4s/%s (%s%%)\t%4s/%s (%s%%)\t%4s/%s (%s%%)\t\n",
                    author.getName(),
                    (int) authorFirsts, (int) firstCount, df.format(percentFirst),
                    (int) authorTrueFirsts, (int) trueFirstCount, df.format(percentTrueFirst),
                    (int) authorPerfectFirsts, (int) perfectFirstCount, df.format(percentPerfectFirst),
                    (int) authorPerfectFirsts, (int) authorFirsts, df.format(percentAccurate));
        }
    }

    public static void wordUseByYear(List<Message> messages, String word) {
        Map<Integer, Integer> usesByYear = new HashMap<Integer, Integer>();
        Map<Integer, Integer> wordsByYear = new HashMap<Integer, Integer>();
        int totalUses = 0;
        int totalWords = 0;

        DecimalFormat df = new DecimalFormat("00.00");


        for (Message message : messages) {
            for (String messageWord : Analyzer.getWords(message.getContent())) {
                if (messageWord.toLowerCase().contains(word.toLowerCase())) {
                    usesByYear.merge(message.getTimestamp().getYear(), 1, Integer::sum);
                    totalUses++;
                }

                wordsByYear.merge(message.getTimestamp().getYear(), 1, Integer::sum);
                totalWords++;
            }
        }

        System.out.println("word use over time stats for " + word);
        System.out.printf("%-10s%-10s%-20s%-20s\n", "year", "count", "% of uses", "% of year's words");

        for (Integer year : usesByYear.keySet()) {
            double percentUse = (double) usesByYear.get(year) / (double) totalUses * 100.0;
            double percentYear = (double) usesByYear.get(year) / (double) wordsByYear.get(year) * 100.0;
            System.out.printf("%-10s%-10s%-20s%-20s\n", 1900 + year, usesByYear.get(year) , df.format(percentUse), df.format(percentYear));
        }
    }

    public static void blakeFirstCheck(List<Message> messages) {
        Map<Author, Integer> blakeFirsts = new HashMap<Author, Integer>();
        int blakeFirstDays = 0;
        int blakeNoFirstDays = 0;
        int currentDate = messages.get(0).getTimestamp().getDate();
        boolean hasFirstToday = false;
        for (Message message : messages) {
            if (message.getContent().toLowerCase().contains("first") && !hasFirstToday) {
                int currentFirstCountForAuthor = blakeFirsts.getOrDefault(message.getAuthor(), 0);
                blakeFirsts.put(message.getAuthor(), currentFirstCountForAuthor + 1);
                hasFirstToday = true;
                blakeFirstDays++;
            }
            if (message.getTimestamp().getDate() != currentDate) {
                // track that we've moved on to a new day
                currentDate = message.getTimestamp().getDate();
                if (!hasFirstToday) {
                    blakeNoFirstDays++;
                }
                hasFirstToday = false;
            }
        }

        Map<Author, Integer> sortedBlakeFirsts = sortByValue(blakeFirsts);
        for (Author author : sortedBlakeFirsts.keySet()) {
            System.out.println("author: " + author.getName() + "\t\tblake firsts: " + sortedBlakeFirsts.get(author));
        }
    }
    public static void firstCheck(List<Message> messages) {
        // keep track of what day we're looking at
        int currentDate = messages.get(0).getTimestamp().getDate();

        // how many times each person has said first
        Map<Author, Integer> firsts = new HashMap<Author, Integer>();
        // how many times someone actually got the first message
        Map<Author, Integer> trueFirsts = new HashMap<Author, Integer>();
        // how many times someone go the first message with the text "first" in the message
        Map<Author, Integer> perfectFirsts = new HashMap<Author, Integer>();

        double firstCount = 0;
        double trueFirstCount = 0;
        double perfectFirstCount = 0;

        // first message in chat a true first, but not be a perfect first or contain first text
        trueFirsts.put(messages.get(0).getAuthor(), 1);
        trueFirstCount++;
        if (messages.get(0).getContent().contains("first")) {
            firsts.put(messages.get(0).getAuthor(), 1);
            perfectFirsts.put(messages.get(0).getAuthor(), 1);
            firstCount++;
            perfectFirstCount++;
        }

        for (Message message : messages) {
            // save off whether this message contained first at all
            boolean saidFirst = message.getContent().toLowerCase().contains("first");
            if (saidFirst) {
                firsts.merge(message.getAuthor(), 1, Integer::sum);
                firstCount++;
            }
            // if we have a new day, we have a true first
            if (message.getTimestamp().getDate() != currentDate) {
                // track that we've moved on to a new day
                currentDate = message.getTimestamp().getDate();
                // increment or store true first
                trueFirsts.merge(message.getAuthor(), 1, Integer::sum);
                trueFirstCount++;
                // if they actually said first, then its a perfect first as well
                if (saidFirst) {
                    perfectFirsts.merge(message.getAuthor(), 1, Integer::sum);
                    perfectFirstCount++;
                }
            }
        }

        Map<Author, Integer> sortedFirsts = Analyzer.sortByValue(firsts);
        Map<Author, Integer> sortedTrueFirsts = Analyzer.sortByValue(trueFirsts);
        Map<Author, Integer> sortedPerfectFirsts = Analyzer.sortByValue(perfectFirsts);

        DecimalFormat df = new DecimalFormat("00.00");
        System.out.println("First Stats:");
        System.out.printf("%-10s%-22s%-22s%-22s%-22s\n","name","firsts","true firsts", "perfect firsts", "accuracy");
        for (Author author : sortedFirsts.keySet()) {
            double authorFirsts = sortedFirsts.getOrDefault(author, 0);
            double authorTrueFirsts = sortedTrueFirsts.getOrDefault(author, 0);
            double authorPerfectFirsts = sortedPerfectFirsts.getOrDefault(author, 0);
            double percentFirst = authorFirsts / firstCount * 100.0;
            double percentTrueFirst = authorTrueFirsts / trueFirstCount * 100.0;
            double percentPerfectFirst = authorPerfectFirsts / perfectFirstCount * 100.0;
            double percentAccurate = authorPerfectFirsts / authorFirsts * 100.0;
            String firstString = authorFirsts + "/" + firstCount + " (" + df.format(percentFirst) + ")";
            String trueFirstString = authorTrueFirsts + "/" + trueFirstCount + " (" + df.format(percentTrueFirst) + ")";
            String perfectFirstString = authorPerfectFirsts + "/" + perfectFirstCount + " (" + df.format(percentPerfectFirst) + ")";
            String accurateString = authorTrueFirsts + "/" + authorFirsts + " (" + df.format(percentAccurate) + ")";
            System.out.printf("%-10s%4s/%s (%s%%)\t%4s/%s (%s%%)\t%4s/%s (%s%%)\t%4s/%s (%s%%)\t\n",
                    author.getName(),
                    (int) authorFirsts, (int) firstCount, df.format(percentFirst),
                    (int) authorTrueFirsts, (int) trueFirstCount, df.format(percentTrueFirst),
                    (int) authorPerfectFirsts, (int) perfectFirstCount, df.format(percentPerfectFirst),
                    (int) authorPerfectFirsts, (int) authorFirsts, df.format(percentAccurate));
        }
    }

    public static void messageLength(List<Message> messages) {
        Map<Integer, Integer> lengths = new HashMap<Integer, Integer>();
        for (Message message : messages) {
            lengths.merge(Analyzer.getWords(message.getContent()).size(), 1, Integer::sum);
            if (Analyzer.getWords(message.getContent()).size() == 68) {
                System.out.println("wow!");
            }
        }

        Map<Integer, Integer> sortedLengths = Analyzer.sortIntegerMapByValue(lengths);
        for (Integer key : sortedLengths.keySet()) {
            System.out.println("message word length: " + key + "\t message frequency: " + sortedLengths.get(key));
        }
    }

    private static List<String> getWords(String text) {
        List<String> words = new ArrayList<String>();
        BreakIterator breakIterator = BreakIterator.getWordInstance();
        breakIterator.setText(text);
        int lastIndex = breakIterator.first();
        while (BreakIterator.DONE != lastIndex) {
            int firstIndex = lastIndex;
            lastIndex = breakIterator.next();
            if (lastIndex != BreakIterator.DONE && Character.isLetterOrDigit(text.charAt(firstIndex))) {
                words.add(text.substring(firstIndex, lastIndex));
            }
        }

        return words;
    }

    public static void longestMessagePerPerson(List<Message> messages) {
        Map<Author, Message> longestMessageMap = new HashMap<Author, Message>();
        for (Message message : messages) {
            if (longestMessageMap.containsKey(message.getAuthor())) {
                if (message.getContent().length() > longestMessageMap.get(message.getAuthor()).getContent().length()) {
                    longestMessageMap.put(message.getAuthor(), message);
                }
            } else {
                longestMessageMap.put(message.getAuthor(), message);
            }
        }

        for (Author author : longestMessageMap.keySet()) {
            Message message = longestMessageMap.get(author);
            int wordCount = message.getContent().split(" ").length;
            int charCont = message.getContent().length();
            System.out.println("author: " + author.getName() + "\t\twords/characters: " + wordCount + "/" + charCont);
        }
    }

    public static void locatePossibleBlasts(List<Message> messages) {
        for (int i = 0; i < messages.size(); i++) {
            Message message = messages.get(i);
            int hour = message.getTimestamp().toInstant().atZone(ZoneId.systemDefault()).getHour();
            if (hour <= 2 && message.getContent().toLowerCase().contains("blast")) {

                System.out.println("#" + i + " -- (" + message.getTimestamp() + ") " + message.getAuthor().getName() + ": " + message.getContent());
            }
        }
    }

    public static void peekMessageIndex(List<Message> messages, int index) {
        System.out.println();
        int lowerBound = Math.max(0, index - 5);
        int upperBound = Math.min(messages.size(), index + 5);
        for (int i = lowerBound; i < index; i++) {
            Message message = messages.get(i);
            System.out.println("#" + i + " -- (" + message.getTimestamp() + ") " + message.getAuthor().getName() + ": " + message.getContent());
        }
        System.out.println("-----------");
        Message indexMessage = messages.get(index);
        System.out.println("#" + index + " -- (" + indexMessage.getTimestamp() + ") " + indexMessage.getAuthor().getName() + ": " + indexMessage.getContent());
        System.out.println("-----------");
        for (int i = index + 1; i <= upperBound; i++) {
            Message message = messages.get(i);
            System.out.println("#" + i + " -- (" + message.getTimestamp() + ") " + message.getAuthor().getName() + ": " + message.getContent());
        }
        System.out.println();
    }

    public static void wordFrequencies(List<Message> messages, String countFile) {
        Set<String> specialCharacters = new HashSet<String>();
        specialCharacters.add("!");
        specialCharacters.add("?");
        specialCharacters.add(".");
        specialCharacters.add(",");
        specialCharacters.add("~");
        specialCharacters.add("-");
        specialCharacters.add("=");
        specialCharacters.add("+");
        specialCharacters.add("%");
        specialCharacters.add("/");

        Map<String, Long> counts = new HashMap<String, Long>();
        Map<String, Long> messageWordCounts = new HashMap<String, Long>();
        Map<String, Double> englishCorpusPercents = new HashMap<String, Double>();
        Map<String, Double> ocdouCorpusPercents = new HashMap<String, Double>();
        Map<String, Double> deltaCorpusPercents = new HashMap<String, Double>();
        long totalOcdouCount = 0;
        long totalCount = 0;
        try (BufferedReader reader = Files.newBufferedReader(Paths.get(countFile))) {
            String line = "";
            while ((line = reader.readLine()) != null) {
                String[] tokens = line.split(",");
                if (tokens.length >= 2) {
                    try {
                        long count = Long.parseLong(tokens[1]);
                        counts.put(tokens[0], count);
                        totalCount += count;
                    } catch (NumberFormatException e) {
                        System.out.println("number error");
                    }
                }
            }
        } catch (IOException e) {
            System.out.println("error");
        }
        for (Message message : messages) {
            for (String word: message.getContent().split(" ")) {
                String parsed = word.toLowerCase();
                for (String specialCharacter : specialCharacters) {
                    parsed = parsed.replace(specialCharacter, "");
                }
                totalOcdouCount++;
                long currentCount = messageWordCounts.getOrDefault(parsed, 0L);
                messageWordCounts.put(parsed, currentCount + 1);
            }
        }
        for (String word : counts.keySet()) {
            long englishCorpusCount = counts.getOrDefault(word, 0L);
            long ocdouCorpusCount = messageWordCounts.getOrDefault(word, 0L);
            double englishPercent = ((double) englishCorpusCount) / ((double) totalCount);
            double ocdouPercent = ((double) ocdouCorpusCount) / ((double) totalOcdouCount);
            double delta = ocdouPercent - englishPercent;
            englishCorpusPercents.put(word, englishPercent);
            ocdouCorpusPercents.put(word, ocdouPercent);
            deltaCorpusPercents.put(word, delta);
        }
        Map<String, Double> sortedEnglishCorpus = sortStringByValue(englishCorpusPercents);
        Map<String, Double> sortedOcdouCorpus = sortStringByValue(ocdouCorpusPercents);
        Map<String, Double> sortedDeltaCorpus = sortStringByValue(deltaCorpusPercents);
        System.out.println(totalCount);
    }

    private static Map<String, Double> sortStringByValue(Map<String, Double> map) {
        List<Map.Entry<String, Double>> list = new ArrayList<>(map.entrySet());
        list.sort(Map.Entry.<String, Double>comparingByValue().reversed());

        Map<String, Double> result = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : list) {
            result.put(entry.getKey(), entry.getValue());
        }

        return result;
    }
}
