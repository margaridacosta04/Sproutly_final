<?php
error_reporting(E_ALL);
ini_set('display_errors', 1);
ini_set('display_startup_errors', 1);
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);
header('Content-Type: application/json; charset=utf-8');

try {
  $conn = new mysqli("localhost", "root", "", "sproutly_db");
  $conn->set_charset("utf8mb4");

  $userId = 0;
  if (isset($_GET["user_id"])) $userId = intval($_GET["user_id"]);
  else if (isset($_GET["viewerUserId"])) $userId = intval($_GET["viewerUserId"]);

  $sql = "
    SELECT
      id,
      name,
      location,
      description,
      motivation,
      photo_url AS photoUrl,
      status,
      manager_user_id
    FROM gardens
    WHERE status = 'ACTIVE'
    ORDER BY id DESC
  ";

  $res = $conn->query($sql);

  $gardens = [];
  while ($row = $res->fetch_assoc()) {
    $gardens[] = [
      "id" => (int)$row["id"],
      "name" => $row["name"] ?? "",
      "location" => $row["location"] ?? null,
      "description" => $row["description"] ?? null,
      "motivation" => $row["motivation"] ?? null,
      "photoUrl" => $row["photoUrl"] ?? null,
      "status" => $row["status"] ?? null,
      "manager_user_id" => isset($row["manager_user_id"]) ? (int)$row["manager_user_id"] : null
    ];
  }

  echo json_encode(["status" => "success", "message" => null, "gardens" => $gardens]);

} catch (Throwable $e) {
  http_response_code(500);
  echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
