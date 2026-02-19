import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class LibraryBookTracker {

    public static void main(String[] args) {
        int validRecords = 0;
        int searchResults = 0;
        int booksAdded = 0;
        int errorsEncountered = 0;

        if (args.length < 2) {
            System.out.println("Error: Not enough arguments.");
            System.out.println("Thank you for using the Library Book Tracker.");
            return;
        }

        String catalogFileName = args[0];
        String operationArg = args[1];

        if (!catalogFileName.endsWith(".txt")) {
            System.out.println("Error: Invalid file name.");
            System.out.println("Thank you for using the Library Book Tracker.");
            return;
        }

        File catalogFile = new File(catalogFileName);
        if (!catalogFile.exists()) {
            try {
                catalogFile.getParentFile().mkdirs();
                catalogFile.createNewFile();
            } catch (IOException e) {
                System.out.println("Error creating catalog file.");
                System.out.println("Thank you for using the Library Book Tracker.");
                return;
            }
        }

        List<Book> books = new ArrayList<>();
        List<String> errorLogs = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(catalogFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                try {
                    String[] parts = line.split(":");
                    if (parts.length != 4) throw new MalformedBookEntryException("Entry does not have 4 fields");

                    String title = parts[0].trim();
                    String author = parts[1].trim();
                    String isbn = parts[2].trim();
                    int copies = Integer.parseInt(parts[3].trim());

                    if (title.isEmpty()) throw new MalformedBookEntryException("Title is empty");
                    if (author.isEmpty()) throw new MalformedBookEntryException("Author is empty");
                    if (!isbn.matches("\\d{13}")) throw new InvalidISBNException("ISBN must be 13 digits");
                    if (copies <= 0) throw new MalformedBookEntryException("Copies must be positive");

                    books.add(new Book(title, author, isbn, copies));
                    validRecords++;
                } catch (Exception e) {
                    errorsEncountered++;
                    errorLogs.add(formatError(line, e));
                }
            }
        } catch (IOException e) {
            System.out.println("Error reading catalog file.");
            System.out.println("Thank you for using the Library Book Tracker.");
            return;
        }

        boolean isAddOperation = operationArg.contains(":");
        boolean isISBNSearch = operationArg.matches("\\d{13}");

        if (isAddOperation) {
            try {
                String[] parts = operationArg.split(":");
                if (parts.length != 4) throw new MalformedBookEntryException("New book entry must have 4 fields");

                String title = parts[0].trim();
                String author = parts[1].trim();
                String isbn = parts[2].trim();
                int copies = Integer.parseInt(parts[3].trim());

                if (title.isEmpty()) throw new MalformedBookEntryException("Title is empty");
                if (author.isEmpty()) throw new MalformedBookEntryException("Author is empty");
                if (!isbn.matches("\\d{13}")) throw new InvalidISBNException("ISBN must be 13 digits");
                if (copies <= 0) throw new MalformedBookEntryException("Copies must be positive");

                books.add(new Book(title, author, isbn, copies));
                books.sort(Comparator.comparing(Book::getTitle));
                saveCatalog(catalogFile, books);
                booksAdded++;
                printHeader();
                System.out.printf("%-30s %-20s %-15s %5d\n", title, author, isbn, copies);
            } catch (Exception e) {
                errorsEncountered++;
                errorLogs.add(formatError(operationArg, e));
            }
        } else if (isISBNSearch) {
            List<Book> result = new ArrayList<>();
            for (Book b : books) {
                if (b.getIsbn().equals(operationArg)) result.add(b);
            }
            if (result.size() > 1) {
                errorsEncountered++;
                System.out.println("Error: More than one book found with this ISBN.");
            } else if (result.size() == 1) {
                printHeader();
                Book b = result.get(0);
                System.out.printf("%-30s %-20s %-15s %5d\n", b.getTitle(), b.getAuthor(), b.getIsbn(), b.getCopies());
                searchResults = 1;
            }
        } else {
            List<Book> result = new ArrayList<>();
            for (Book b : books) {
                if (b.getTitle().toLowerCase().contains(operationArg.toLowerCase())) result.add(b);
            }
            if (!result.isEmpty()) {
                printHeader();
                for (Book b : result) {
                    System.out.printf("%-30s %-20s %-15s %5d\n", b.getTitle(), b.getAuthor(), b.getIsbn(), b.getCopies());
                }
                searchResults = result.size();
            }
        }

        writeErrors(catalogFile.getParent(), errorLogs);

        System.out.println("Valid records processed: " + validRecords);
        System.out.println("Search results: " + searchResults);
        System.out.println("Books added: " + booksAdded);
        System.out.println("Errors encountered: " + errorsEncountered);
        System.out.println("Thank you for using the Library Book Tracker.");
    }

    private static String formatError(String text, Exception e) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        return "(" + time + ") " + e.getClass().getSimpleName() + ": \"" + text + "\" - " + e.getMessage();
    }

    private static void saveCatalog(File file, List<Book> books) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            for (Book b : books) {
                bw.write(b.getTitle() + ":" + b.getAuthor() + ":" + b.getIsbn() + ":" + b.getCopies());
                bw.newLine();
            }
        } catch (IOException e) { }
    }

    private static void writeErrors(String folder, List<String> errors) {
        if (errors.isEmpty()) return;
        File errorFile = new File(folder, "errors.log");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(errorFile, true))) {
            for (String e : errors) {
                bw.write(e);
                bw.newLine();
            }
        } catch (IOException e) { }
    }

    private static void printHeader() {
        System.out.printf("%-30s %-20s %-15s %5s\n", "Title", "Author", "ISBN", "Copies");
    }
}
