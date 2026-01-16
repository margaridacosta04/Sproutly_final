<?php
header("Content-Type: application/json; charset=UTF-8");
mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

try {
  $conn = new mysqli("localhost", "root", "", "sproutly_db");
  $conn->set_charset("utf8mb4");

  $raw = file_get_contents("php://input");
  $data = json_decode($raw, true);

  if (!is_array($data)) {
    http_response_code(400);
    echo json_encode(["status"=>"error","message"=>"JSON inválido"]);
    exit();
  }

  $postId = isset($data["postId"]) ? intval($data["postId"]) : 0;
  $userId = isset($data["userId"]) ? intval($data["userId"]) : 0;

  if ($postId <= 0 || $userId <= 0) {
    http_response_code(400);
    echo json_encode(["status"=>"error","message"=>"postId/userId inválidos"]);
    exit();
  }

  // existe?
  $stmt = $conn->prepare("SELECT 1 FROM post_likes WHERE post_id=? AND user_id=? LIMIT 1");
  $stmt->bind_param("ii", $postId, $userId);
  $stmt->execute();
  $exists = $stmt->get_result()->num_rows > 0;
  $stmt->close();

  if ($exists) {
    $stmt = $conn->prepare("DELETE FROM post_likes WHERE post_id=? AND user_id=?");
    $stmt->bind_param("ii", $postId, $userId);
    $stmt->execute();
    $stmt->close();
    $liked = false;
  } else {
    $stmt = $conn->prepare("INSERT IGNORE INTO post_likes(post_id,user_id) VALUES(?,?)");
    $stmt->bind_param("ii", $postId, $userId);
    $stmt->execute();
    $stmt->close();
    $liked = true;
  }

  $stmt = $conn->prepare("SELECT COUNT(*) AS c FROM post_likes WHERE post_id=?");
  $stmt->bind_param("i", $postId);
  $stmt->execute();
  $row = $stmt->get_result()->fetch_assoc();
  $stmt->close();

  echo json_encode([
    "status" => "success",
    "liked" => $liked,
    "likeCount" => intval($row["c"])
  ]);

  $conn->close();

} catch (Throwable $e) {
  http_response_code(500);
  echo json_encode(["status"=>"error","message"=>$e->getMessage()]);
}
