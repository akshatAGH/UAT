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

@Component
public class ListUtils {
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

    public static List<Long> collectUniqueValues(List<List<Long>> values) {
        HashSet<Long> uniqueValues = new HashSet<>();
        for (List<Long> value : values) {
            uniqueValues.addAll(value);
        }
        return new ArrayList<>(uniqueValues);
    }
}
