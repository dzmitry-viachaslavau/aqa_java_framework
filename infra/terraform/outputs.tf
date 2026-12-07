output "results_bucket" { value = aws_s3_bucket.results.bucket }
output "results_queue_url" { value = aws_sqs_queue.results.url }
output "results_dlq_url" { value = aws_sqs_queue.results_dlq.url }
output "parser_function" { value = aws_lambda_function.parser.function_name }
output "dashboard" { value = aws_cloudwatch_dashboard.runs.dashboard_name }
output "runner_function" { value = aws_lambda_function.runner.function_name }
output "test_run_state_machine" { value = aws_sfn_state_machine.test_run.arn }
