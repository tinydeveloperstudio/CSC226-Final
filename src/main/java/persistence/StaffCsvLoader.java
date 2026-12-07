package persistence;

import model.StaffMember;
import model.Seniority;
import service.Result;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import service.StaffRoster;

public class StaffCsvLoader {

    public static final String DEFAULT_PATH = "data/staff.csv";

    private static final Logger LOG = Logger.getLogger(StaffCsvLoader.class.getName());

    private static final int COLUMN_COUNT = 5;
    private static final String HEADER_START = "staffId";
    private static final char BYTE_ORDER_MARK = '﻿';

    private int skippedRows;



    public Result<Integer> load(String path, StaffRoster roster) {
        if (roster == null) {
            return new Result<>(false, 0, "Staff roster cannot be null");
        }

        Path file = Path.of(path);

        if (!Files.isRegularFile(file)) {
            return new Result<>(false, 0, "Couldn't find " + path);
        }

        int loadedCount = 0;
        skippedRows = 0;

        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                if (lineNumber == 1 && !line.isEmpty() && line.charAt(0) == BYTE_ORDER_MARK) {
                    line = line.substring(1);
                }

                if (line.isBlank() || (lineNumber == 1 && line.startsWith(HEADER_START))) {
                    continue;
                }

                try {
                    StaffMember staff = parseRow(CsvUtil.parseLine(line)); //Converts the CSV row into a StaffMember
                    roster.addStaff(staff); //Adds that staff member to the existing roster.
                    loadedCount++;

                } catch (IllegalArgumentException badRow) {
                    skippedRows++;
                    LOG.warning(path + " line " + lineNumber + " skipped: " + badRow.getMessage());
                }
            }

        } catch (IOException e) {
            return new Result<>(false, 0, "Couldn't read " + path + ": " + e.getMessage());
        }

        return new Result<>(true, loadedCount, "Loaded " + loadedCount + " staff members");
    }

    private static StaffMember parseRow(List<String> fields) {
        if (fields.size() != COLUMN_COUNT) {
            throw new IllegalArgumentException(
                "Expected " + COLUMN_COUNT + " columns but found " + fields.size()
            );
        }

        String staffId = fields.get(0).trim();
        String name = fields.get(1).trim();
        String seniorityValue = fields.get(2).trim();
        String caseLoadValue = fields.get(3).trim();
        String availableValue = fields.get(4).trim();

        if (staffId.isEmpty() || name.isEmpty()) {
            throw new IllegalArgumentException("Staff ID and name cannot be blank");
        }

        Seniority seniority;

        try {
            seniority = Seniority.valueOf(seniorityValue);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid seniority: " + seniorityValue);
        }

        int caseLoad;

        try {
            caseLoad = Integer.parseInt(caseLoadValue);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid case load: " + caseLoadValue);
        }

        if (caseLoad < 0) {
            throw new IllegalArgumentException("Case load cannot be negative");
        }

        boolean available;

        if (availableValue.equalsIgnoreCase("true")) {
            available = true;
        } else if (availableValue.equalsIgnoreCase("false")) {
            available = false;
        } else {
            throw new IllegalArgumentException("Invalid availability: " + availableValue);
        }

        StaffMember staff = new StaffMember(staffId, name, seniority);
        staff.setCaseLoad(caseLoad);
        staff.setAvailable(available);

        return staff;
    }
}
