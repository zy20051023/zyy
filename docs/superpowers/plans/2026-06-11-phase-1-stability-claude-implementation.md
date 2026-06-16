# Phase 1 Stability Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make the new Phase 0 regression tests pass by removing the hotel `350` fake price fallback and adding stable schedule alignment fields.

**Architecture:** Keep this first implementation narrow. Do not introduce the full `PlaceCandidate` layer yet. Add the smallest model/DTO fields needed so itinerary items can carry stable candidate metadata, and stop representing unknown hotel prices as a real fixed value.

**Tech Stack:** Java 11, Spring Boot 2.7, Maven, JUnit 5.

---

## Current RED Test

Run:

```powershell
cd backend
mvn -Dtest=PlanningRegressionTest test
```

Expected before implementation:

- `externalHotelWithoutCostIsNotFrozenAsDefault350Price` fails because missing hotel POI cost becomes `350`.
- `scheduleItemHasStableCandidateFieldsForMapTimelineAlignment` fails because `TravelPlanDto.ScheduleItem` has no `candidateId`, `location`, or `placeType` fields.

## Files

- Modify: `backend/src/main/java/com/travelassistant/model/Hotel.java`
- Modify: `backend/src/main/java/com/travelassistant/dto/TravelPlanDto.java`
- Modify: `backend/src/main/java/com/travelassistant/service/DestinationResourceService.java`
- Modify: `backend/src/main/java/com/travelassistant/service/ai/AiTravelPlannerService.java`
- Test already exists: `backend/src/test/java/com/travelassistant/service/PlanningRegressionTest.java`

Do not modify frontend files in this task. Do not refactor `DestinationResourceService` yet. Do not introduce the full `PlaceCandidate` abstraction in this task.

## Task 1: Stop Treating Unknown External Hotel Price As Real 350

- [ ] **Step 1: Inspect current hotel mapping**

Read `DestinationResourceService.searchHotels(...)`. Current bug shape:

```java
hotels.add(new Hotel(city, name, value(poi, "business_area", city), "待确认",
        cost(poi, 350), rating(poi),
        "来自外部 POI 搜索，预订前请在酒店平台确认价格、评分和取消规则。"));
```

- [ ] **Step 2: Add hotel price confidence fields**

In `Hotel.java`, add fields:

```java
private String priceLabel;
private String priceConfidence;
```

Add getters/setters:

```java
public String getPriceLabel() {
    return priceLabel;
}

public void setPriceLabel(String priceLabel) {
    this.priceLabel = priceLabel;
}

public String getPriceConfidence() {
    return priceConfidence;
}

public void setPriceConfidence(String priceConfidence) {
    this.priceConfidence = priceConfidence;
}
```

Keep the existing constructor intact for compatibility. Set default values in the existing constructor:

```java
this.priceLabel = pricePerNight > 0 ? "约 " + pricePerNight + " 元/晚" : "价格待确认";
this.priceConfidence = pricePerNight > 0 ? "ESTIMATED" : "UNKNOWN";
```

- [ ] **Step 3: Change external hotel mapping**

In `DestinationResourceService.searchHotels(...)`, parse hotel cost without a fake fallback:

```java
int price = cost(poi, 0);
Hotel hotel = new Hotel(city, name, value(poi, "business_area", city), "待确认",
        price, rating(poi),
        "来自外部 POI 搜索，预订前请在酒店平台确认价格、评分和取消规则。");
if (price > 0) {
    hotel.setPriceLabel("约 " + price + " 元/晚");
    hotel.setPriceConfidence("ESTIMATED");
} else {
    hotel.setPriceLabel("价格待确认");
    hotel.setPriceConfidence("UNKNOWN");
}
hotels.add(hotel);
```

Do not use `350` anywhere as hotel fallback.

- [ ] **Step 4: Expose hotel price metadata in API DTO**

In `TravelPlanDto.HotelRecommendation`, add:

```java
private String priceLabel;
private String priceConfidence;
```

Add getters/setters for both fields.

In `AiTravelPlannerService.toHotelRecommendation(...)`, map:

```java
item.setPriceLabel(hotel.getPriceLabel());
item.setPriceConfidence(hotel.getPriceConfidence());
```

## Task 2: Add Stable Schedule Alignment Fields

- [ ] **Step 1: Add fields to ScheduleItem**

In `TravelPlanDto.ScheduleItem`, add:

```java
private String candidateId;
private String location;
private String placeType;
```

Add getters/setters:

```java
public String getCandidateId() { return candidateId; }
public void setCandidateId(String candidateId) { this.candidateId = candidateId; }
public String getLocation() { return location; }
public void setLocation(String location) { this.location = location; }
public String getPlaceType() { return placeType; }
public void setPlaceType(String placeType) { this.placeType = placeType; }
```

- [ ] **Step 2: Populate fields where deterministic code creates schedule items**

In `AiTravelPlannerService.requestedScheduleItem(...)`, add:

```java
item.setCandidateId(spot.getExternalPoiId());
item.setLocation(spot.getLocation());
item.setPlaceType("SCENIC");
```

In `AiTravelPlannerService.applyFoodToScheduleItem(...)`, add:

```java
item.setPlaceType("FOOD");
```

If `Food` has no stable ID/location yet, do not invent name-overlap logic. Leave `candidateId` and `location` null for food in this first task.

## Task 3: Verify

- [ ] **Step 1: Run the focused regression test**

```powershell
cd backend
mvn -Dtest=PlanningRegressionTest test
```

Expected: PASS.

- [ ] **Step 2: Run nearby tests**

```powershell
cd backend
mvn -Dtest=DestinationResourceServiceTest,AiTravelPlannerServiceTest test
```

Expected: PASS, or document exact failures in `HANDOFF.md`.

- [ ] **Step 3: Update `HANDOFF.md`**

Append:

```markdown
## Claude Implementation - yyyy-MM-dd HH:mm

结论：DONE / DONE_WITH_CONCERNS / BLOCKED

完成：
- ...

测试：
- `mvn -Dtest=PlanningRegressionTest test`：PASS/FAIL
- `mvn -Dtest=DestinationResourceServiceTest,AiTravelPlannerServiceTest test`：PASS/FAIL

需要 Codex 审查：
- ...
```

Do not commit. Codex will review the diff next.
