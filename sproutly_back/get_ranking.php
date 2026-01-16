<?php
header("Content-Type: application/json; charset=UTF-8");

$conn = new mysqli("localhost", "root", "", "sproutly_db");
if ($conn->connect_error) { echo json_encode(["status"=>"error","message"=>"Erro BD"]); exit(); }

$sql = "
  SELECT
    u.id,
    u.name,
    u.email,
    COUNT(pl.user_id) AS likeScore
  FROM users u
  LEFT JOIN posts p ON p.user_id = u.id
  LEFT JOIN post_likes pl ON pl.post_id = p.id
  GROUP BY u.id, u.name, u.email
  ORDER BY likeScore DESC, u.name ASC
  LIMIT 50
";

$res = $conn->query($sql);
$rows = [];
while ($r = $res->fetch_assoc()) {
  $rows[] = [
    "userId" => intval($r["id"]),
    "name" => $r["name"],
    "email" => $r["email"],
    "likeScore" => intval($r["likeScore"])
  ];
}

echo json_encode(["status"=>"success","ranking"=>$rows]);

$conn->close();
