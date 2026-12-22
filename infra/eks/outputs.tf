output "cluster_name" { value = aws_eks_cluster.this.name }
output "videos_bucket" { value = aws_s3_bucket.videos.bucket }
