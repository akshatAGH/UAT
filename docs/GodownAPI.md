# Godown API - cURL Examples

This document contains cURL commands to test all the Godown entity endpoints.

## Base URL

```
http://localhost:8080/api/v1/mill-mitra/inventory/godown
```

## Authentication

Replace `YOUR_JWT_TOKEN` with your actual JWT token in all requests below.

---

## 1. Create a Single Godown

**Endpoint:** `POST /create`

```bash
curl -X POST "http://localhost:8080/api/v1/mill-mitra/inventory/godown/create" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "name": "Main Warehouse",
    "nameHindi": "मुख्य भंडार",
    "code": "GD001",
    "location": "Sector 15, Industrial Area",
    "locationHindi": "सेक्टर 15, औद्योगिक क्षेत्र",
    "capacity": 5000,
    "capacityUnit": "Quintal",
    "description": "Primary storage facility for wheat and grains",
    "descriptionHindi": "गेहूं और अनाज के लिए प्राथमिक भंडारण सुविधा",
    "contactPerson": "Rajesh Kumar",
    "contactNumber": "9876543210",
    "isActive": true
  }'
```

---

## 2. Create Multiple Godowns (Batch)

**Endpoint:** `POST /create-batch`

```bash
curl -X POST "http://localhost:8080/api/v1/mill-mitra/inventory/godown/create-batch" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '[
    {
      "name": "Secondary Warehouse",
      "nameHindi": "द्वितीयक भंडार",
      "code": "GD002",
      "location": "Sector 20, Industrial Area",
      "locationHindi": "सेक्टर 20, औद्योगिक क्षेत्र",
      "capacity": 3000,
      "capacityUnit": "Quintal",
      "description": "Secondary storage for overflow",
      "descriptionHindi": "अतिप्रवाह के लिए द्वितीयक भंडारण",
      "contactPerson": "Suresh Singh",
      "contactNumber": "9876543211",
      "isActive": true
    },
    {
      "name": "Cold Storage",
      "nameHindi": "शीत भंडारण",
      "code": "GD003",
      "location": "Highway Road",
      "locationHindi": "राजमार्ग सड़क",
      "capacity": 2000,
      "capacityUnit": "Quintal",
      "description": "Temperature controlled storage",
      "descriptionHindi": "तापमान नियंत्रित भंडारण",
      "contactPerson": "Amit Patel",
      "contactNumber": "9876543212",
      "isActive": true
    }
  ]'
```

---

## 3. Get All Godowns

**Endpoint:** `GET /all`

### Without pagination or search:

```bash
curl -X GET "http://localhost:8080/api/v1/mill-mitra/inventory/godown/all" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### With pagination (limit to 10 records):

```bash
curl -X GET "http://localhost:8080/api/v1/mill-mitra/inventory/godown/all?count=10" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### With search:

```bash
curl -X GET "http://localhost:8080/api/v1/mill-mitra/inventory/godown/all?search=warehouse" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### With both pagination and search:

```bash
curl -X GET "http://localhost:8080/api/v1/mill-mitra/inventory/godown/all?count=5&search=main" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

---

## 4. Get All Active Godowns

**Endpoint:** `GET /active`

```bash
curl -X GET "http://localhost:8080/api/v1/mill-mitra/inventory/godown/active" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

---

## 5. Get Godown by ID

**Endpoint:** `GET /{id}`

```bash
curl -X GET "http://localhost:8080/api/v1/mill-mitra/inventory/godown/1" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

---

## 6. Get Godown by Code

**Endpoint:** `GET /code/{code}`

```bash
curl -X GET "http://localhost:8080/api/v1/mill-mitra/inventory/godown/code/GD001" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

---

## 7. Update Godown (Full Update)

**Endpoint:** `PUT /update/{id}`

```bash
curl -X PUT "http://localhost:8080/api/v1/mill-mitra/inventory/godown/update/1" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "name": "Main Warehouse - Updated",
    "nameHindi": "मुख्य भंडार - अद्यतन",
    "code": "GD001",
    "location": "Sector 15, Industrial Area - Plot 5",
    "locationHindi": "सेक्टर 15, औद्योगिक क्षेत्र - प्लॉट 5",
    "capacity": 6000,
    "capacityUnit": "Quintal",
    "description": "Expanded primary storage facility",
    "descriptionHindi": "विस्तारित प्राथमिक भंडारण सुविधा",
    "contactPerson": "Rajesh Kumar",
    "contactNumber": "9876543210",
    "isActive": true
  }'
```

---

## 8. Partial Update Godown

**Endpoint:** `PATCH /update/{id}`

### Update only capacity:

```bash
curl -X PATCH "http://localhost:8080/api/v1/mill-mitra/inventory/godown/update/1" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "capacity": 7000
  }'
```

### Update multiple fields:

```bash
curl -X PATCH "http://localhost:8080/api/v1/mill-mitra/inventory/godown/update/1" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "contactPerson": "New Manager Name",
    "contactNumber": "9999999999",
    "description": "Updated description"
  }'
```

---

## 9. Toggle Godown Status

**Endpoint:** `PATCH /{id}/toggle-status`

### Activate a godown:

```bash
curl -X PATCH "http://localhost:8080/api/v1/mill-mitra/inventory/godown/1/toggle-status?isActive=true" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### Deactivate a godown:

```bash
curl -X PATCH "http://localhost:8080/api/v1/mill-mitra/inventory/godown/1/toggle-status?isActive=false" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

---

## 10. Delete Godown (Soft Delete)

**Endpoint:** `DELETE /delete/{id}`

```bash
curl -X DELETE "http://localhost:8080/api/v1/mill-mitra/inventory/godown/delete/1" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

---

## PowerShell Alternative Commands

For Windows PowerShell users, replace `\` with `` ` `` (backtick) for line continuation:

```powershell
# Example: Create a Single Godown
curl.exe -X POST "http://localhost:8080/api/v1/mill-mitra/inventory/godown/create" `
  -H "Content-Type: application/json" `
  -H "Authorization: Bearer YOUR_JWT_TOKEN" `
  -d '{
    "name": "Main Warehouse",
    "nameHindi": "मुख्य भंडार",
    "code": "GD001",
    "location": "Sector 15, Industrial Area",
    "locationHindi": "सेक्टर 15, औद्योगिक क्षेत्र",
    "capacity": 5000,
    "capacityUnit": "Quintal",
    "description": "Primary storage facility",
    "descriptionHindi": "प्राथमिक भंडारण सुविधा",
    "contactPerson": "Rajesh Kumar",
    "contactNumber": "9876543210",
    "isActive": true
  }'
```

---

## Common Response Format

All endpoints return responses in the following format:

### Success Response:

```json
{
  "status": 200,
  "message": "Success",
  "data": {
    "id": 1,
    "name": "Main Warehouse",
    "nameHindi": "मुख्य भंडार",
    "code": "GD001",
    "location": "Sector 15, Industrial Area",
    "locationHindi": "सेक्टर 15, औद्योगिक क्षेत्र",
    "capacity": 5000,
    "capacityUnit": "Quintal",
    "description": "Primary storage facility",
    "descriptionHindi": "प्राथमिक भंडारण सुविधा",
    "contactPerson": "Rajesh Kumar",
    "contactNumber": "9876543210",
    "isActive": true,
    "createdAt": "2025-12-26T10:30:00.000",
    "updatedAt": "2025-12-26T10:30:00.000",
    "createdBy": 1,
    "updatedBy": 1,
    "associatedMillIds": [
      1,
      2
    ]
  }
}
```

### Error Response:

```json
{
  "status": 400,
  "message": "Godown with code GD001 already exists",
  "data": null
}
```

---

## Testing Tips

1. **Replace YOUR_JWT_TOKEN**: Make sure to replace `YOUR_JWT_TOKEN` with a valid authentication token.

2. **Test in Order**:
    - First create godowns (endpoints 1 or 2)
    - Then test read operations (endpoints 3-6)
    - Test update operations (endpoints 7-8)
    - Finally test delete (endpoint 10)

3. **Check Response**: Always verify the response status and data to ensure operations completed successfully.

4. **Use Postman**: For easier testing, you can import these cURL commands directly into Postman.

5. **Windows CMD**: If using Windows Command Prompt (cmd), you may need to escape double quotes with `\` or use a tool
   like `curl.exe` instead of the PowerShell alias.

---

## Field Descriptions

| Field            | Type       | Required | Description                           |
|------------------|------------|----------|---------------------------------------|
| name             | String     | Yes      | Name of the godown (English)          |
| nameHindi        | String     | No       | Name of the godown (Hindi)            |
| code             | String     | Yes      | Unique identifier code                |
| location         | String     | No       | Physical location (English)           |
| locationHindi    | String     | No       | Physical location (Hindi)             |
| capacity         | BigDecimal | No       | Storage capacity                      |
| capacityUnit     | String     | No       | Unit of capacity (e.g., Quintal, Ton) |
| description      | String     | No       | Description (English)                 |
| descriptionHindi | String     | No       | Description (Hindi)                   |
| contactPerson    | String     | No       | Name of contact person                |
| contactNumber    | String     | No       | Contact phone number                  |
| isActive         | Boolean    | No       | Active status (default: true)         |

---

## Notes

- The `code` field must be unique across all godowns.
- Soft delete is implemented, so deleted records are not physically removed from the database.
- All endpoints return standardized responses with status, message, and data fields.
- Search functionality works across multiple fields (name, code, location, etc.) in both English and Hindi.

