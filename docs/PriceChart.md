Create Price Chart Request
Option 1: Simple - Just ExMill Price IDs

```json
{
  "chartDate": "2025-12-05",
  "chartName": "Daily Price Chart",
  "exMillPriceIds": [
    1,
    3,
    5,
    7,
    19
  ]
}
```

Option 3: Only Items with Custom MRP

```json
{
  "chartDate": "2025-12-05",
  "chartName": "Daily Price Chart",
  "items": [
    {
      "exMillPriceId": 1,
      "mrpPerUnit": null
    },
    {
      "exMillPriceId": 7,
      "mrpPerUnit": 38.00
    },
    {
      "exMillPriceId": 19,
      "mrpPerUnit": 45.00
    }
  ]
}
```

Update Price Chart Request
Option 1: Update Chart Details Only

```json
{
  "id": 1,
  "chartDate": "2025-12-06",
  "chartName": "Updated Price Chart"
}
```

Option 2: Update MRP Values

```json
{
  "id": 1,
  "itemUpdates": [
    {
      "itemId": 5,
      "mrpPerUnit": 42.00
    },
    {
      "itemId": 8,
      "mrpPerUnit": 50.00,
      "pricePerUnit": 18.50,
      "pricePerQuintal": 3700.00
    }
  ]
}
```

Option 3: Add New Items

```json
{
  "id": 1,
  "addExMillPriceIds": [
    10,
    12
  ],
  "addItems": [
    {
      "exMillPriceId": 15,
      "mrpPerUnit": 55.00
    }
  ]
}
```

Option 4: Remove Items

```json
{
  "id": 1,
  "removeItemIds": [
    3,
    5
  ]
}
```

Option 5: Full Update (All Operations)

```json
{
  "id": 1,
  "chartDate": "2025-12-06",
  "chartName": "Updated Daily Chart",
  "itemUpdates": [
    {
      "itemId": 5,
      "mrpPerUnit": 42.00
    }
  ],
  "addExMillPriceIds": [
    10,
    12
  ],
  "addItems": [
    {
      "exMillPriceId": 15,
      "mrpPerUnit": 55.00,
      "pricePerUnit": 20.00,
      "pricePerQuintal": 4000.00
    }
  ],
  "removeItemIds": [
    3
  ]
}
```