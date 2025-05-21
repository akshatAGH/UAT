/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * Utility class for list operations.
 * This class provides methods to update, remove, and check elements in lists of Long type.
 */
@Component
public class ListUtils {
    /**
     * Updates the existing list with a new ID.
     * If the new ID is null, it returns an empty list.
     * If the existing list is null, it creates a new list with the new ID.
     * Otherwise, it adds the new ID to the existing list and returns it.
     *
     * @param existingIds The existing list of IDs.
     * @param newId       The new ID to be added.
     * @return The updated list of IDs.
     */
    public static List<Long> updateList(List<Long> existingIds, Long newId) {
        if (newId == null && existingIds == null) {
            return List.of();
        } else if (existingIds == null) {
            return List.of(newId);
        } else {
            HashSet<Long> brokerIdSet = new HashSet<>(existingIds);
            brokerIdSet.add(newId);
            return new ArrayList<>(brokerIdSet);
        }
    }

    /**
     * Updates the existing list with a new list of IDs.
     * If both lists are null, it returns an empty list.
     * If the new list is null, it returns the existing list.
     * If the existing list is null, it creates a new list with the new IDs.
     * Otherwise, it adds all new IDs to the existing list and returns it.
     *
     * @param existingIds The existing list of IDs.
     * @param newId       The new list of IDs to be added.
     * @return The updated list of IDs.
     */
    public static List<Long> updateList(List<Long> existingIds, List<Long> newId) {
        if (newId == null && existingIds == null) {
            return List.of();
        } else if (newId == null) {
            return existingIds;
        } else if (existingIds == null) {
            return newId;
        } else {
            HashSet<Long> brokerIdSet = new HashSet<>(existingIds);
            brokerIdSet.addAll(newId);
            return new ArrayList<>(brokerIdSet);
        }
    }

    /**
     * Removes an ID from the existing list.
     * If the ID is null and the existing list is null, it returns an empty list.
     * If the existing list is null, it returns an empty list.
     * If the ID is null, it returns an empty list.
     * Otherwise, it removes the ID from the existing list and returns it.
     *
     * @param existingIds The existing list of IDs.
     * @param removeId    The ID to be removed.
     * @return The updated list of IDs after removal.
     */
    public static List<Long> removeList(List<Long> existingIds, Long removeId) {
        if (removeId == null && existingIds == null) {
            return List.of();
        } else if (existingIds == null) {
            return new ArrayList<>();
        } else if (removeId == null) {
            return new ArrayList<>();
        } else {
            HashSet<Long> brokerIdSet = new HashSet<>(existingIds);
            brokerIdSet.remove(removeId);
            return new ArrayList<>(brokerIdSet);
        }
    }

    /**
     * Removes a list of IDs from the existing list.
     * If the list of IDs to remove is empty, it returns the existing list.
     * If both lists are null, it returns an empty list.
     * If the existing list is null, it returns an empty list.
     * If the list of IDs to remove is null, it returns an empty list.
     * Otherwise, it removes all IDs in the removeIds from the existingIds and returns it.
     *
     * @param existingIds The existing list of IDs.
     * @param removeIds   The list of IDs to be removed.
     * @return The updated list of IDs after removal.
     */
    public static List<Long> removeList(List<Long> existingIds, List<Long> removeIds) {
        if (removeIds.isEmpty()) {
            return existingIds;
        }
        Long removeId = removeIds.get(0);
        if (removeId == null && existingIds == null) {
            return List.of();
        } else if (existingIds == null) {
            return new ArrayList<>();
        } else if (removeId == null) {
            return new ArrayList<>();
        } else {
            HashSet<Long> brokerIdSet = new HashSet<>(existingIds);
            brokerIdSet.remove(removeId);
            return new ArrayList<>(brokerIdSet);
        }
    }

    /**
     * Removes all IDs in the removeIds list from the existingIds list.
     * If the removeIds list is null or empty, it returns the existingIds list.
     * If the existingIds list is null or empty, it returns an empty immutable list.
     * Otherwise, it removes all matching IDs and returns a new list.
     *
     * @param existingIds The existing list of IDs.
     * @param removeIds   The list of IDs to be removed.
     * @return The updated list of IDs after removal.
     */
    public static List<Long> removeAllRequestIds(List<Long> existingIds, List<Long> removeIds) {
        if (removeIds == null || removeIds.isEmpty()) {
            return existingIds;
        }
        if (existingIds == null || existingIds.isEmpty()) {
            return List.of(); // Return an empty immutable list
        }

        HashSet<Long> brokerIdSet = new HashSet<>(existingIds);
        removeIds.forEach(brokerIdSet::remove); // Efficiently remove all matching IDs
        return new ArrayList<>(brokerIdSet); // Convert back to a list
    }

    /**
     * Checks if any ID in the checkingList is present in the orginalList.
     * If the orginalList is null, it returns false.
     * If the checkingList is null, it returns true.
     * Otherwise, it checks for any matching IDs and returns true or false accordingly.
     *
     * @param orginalList  The original list of IDs.
     * @param checkingList The list of IDs to check against the original list.
     * @return True if any ID in checkingList is present in orginalList, false otherwise.
     */
    public static boolean isContain(List<Long> orginalList, List<Long> checkingList) {
        if (orginalList == null) {
            return false;
        } else if (checkingList == null) {
            return true;
        }
        for (Long id : checkingList) {
            if (orginalList.contains(id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Collects unique values from a list of lists of Long type.
     * It iterates through each list and adds all values to a HashSet to ensure uniqueness.
     * Finally, it converts the HashSet back to a List and returns it.
     *
     * @param values The list of lists of a Long type.
     * @return A list containing unique Long values.
     */
    public static List<Long> collectUniqueValues(List<List<Long>> values) {
        HashSet<Long> uniqueValues = new HashSet<>();
        for (List<Long> value : values) {
            uniqueValues.addAll(value);
        }
        return new ArrayList<>(uniqueValues);
    }
}
