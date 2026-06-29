variable "tenancy" {
  description = "OCID do tenancy OCI"
  type        = string
  sensitive   = true
}

variable "user" {
  description = "OCID do usuário OCI"
  type        = string
  sensitive   = true
}

variable "fingerprint" {
  description = "Fingerprint da chave de API OCI"
  type        = string
  sensitive   = true
}

variable "oci_api_key" {
  description = "Conteúdo da chave privada RSA para autenticação na API OCI"
  type        = string
  sensitive   = true
}

variable "ssh_public_key" {
  description = "Chave pública SSH para acesso à VM"
  type        = string
  sensitive   = true
}

variable "compartment_id" {
  description = "OCID do compartment (usar tenancy OCID para root)"
  type        = string
}

variable "region" {
  description = "Região OCI"
  type        = string
  default     = "sa-saopaulo-1"
}

variable "instance_shape" {
  description = "Shape da instância"
  type        = string
  default     = "VM.Standard.E2.1.Micro"
}

variable "instance_ocpus" {
  description = "Número de OCPUs"
  type        = number
  default     = 1
}

variable "instance_memory_gb" {
  description = "Memória em GB"
  type        = number
  default     = 2
}