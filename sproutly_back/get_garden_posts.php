<?php
header("Content-Type: application/json; charset=UTF-8");

$conn = new mysqli("localhost", "root", "", "sproutly_db");
if ($conn->connect_error) { echo json_encode(["status"=>"error","message"=>"Erro BD"]); exit(); }

$gardenId = isset($_GET["gardenId"]) ? intval($_GET["gardenId"]) : 0;
$viewerUserId = isset($_GET["viewerUserId"]) ? intval($_GET["viewerUserId"]) : 0;

if ($gardenId <= 0) {
  http_response_code(400);
  echo json_encode(["status"=>"error","message"=>"gardenId inválido"]);
  exit();
}

$sql = "
  SELECT
    p.id,
    p.user_id,
    u.name AS user_name,
    p.garden_id,
    g.name AS garden_name,
    p.caption,
    p.image_url,
    p.created_at,
    (SELECT COUNT(*) FROM post_likes pl WHERE pl.post_id = p.id) AS likeCount,
    (SELECT COUNT(*) FROM post_likes pl2 WHERE pl2.post_id = p.id AND pl2.user_id = ?) AS likedByMe
  FROM posts p
  INNER JOIN users u ON u.id = p.user_id
  INNER JOIN gardens g ON g.id = p.garden_id
  WHERE p.garden_id = ?
  ORDER BY p.created_at DESC
";

$stmt = $conn->prepare($sql);
$stmt->bind_param("ii", $viewerUserId, $gardenId);
$stmt->execute();
$res = $stmt->get_result();

$posts = [];
while ($row = $res->fetch_assoc()) {
  $posts[] = [
    "id" => intval($row["id"]),
    "user_id" => intval($row["user_id"]),
    "user_name" => $row["user_name"],
    "garden_id" => intval($row["garden_id"]),
    "garden_name" => $row["garden_name"],
    "caption" => $row["caption"],
    "image_url" => $row["image_url"],
    "created_at" => $row["created_at"],
    "likeCount" => intval($row["likeCount"]),
    "likedByMe" => intval($row["likedByMe"]) > 0
  ];
}

echo json_encode(["status"=>"success","posts"=>$posts]);

$stmt->close();
$conn->close();
