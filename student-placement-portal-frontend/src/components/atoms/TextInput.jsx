export function TextInput({ multiline = false, ...props }) {
  if (multiline) {
    return <textarea {...props} />
  }
  return <input {...props} />
}
