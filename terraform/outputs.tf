output "instance_ip" {
  description = "IP público da instância"
  value       = oci_core_instance.app.public_ip
}

output "ssh_command" {
  description = "Comando SSH para conectar"
  value       = "ssh ubuntu@${oci_core_instance.app.public_ip}"
}