import { TextInput } from '../atoms/TextInput'

export function FormField({
  label,
  name,
  id = name,
  type = 'text',
  multiline = false,
  className = '',
  ...inputProps
}) {
  return (
    <label className={['field', className].filter(Boolean).join(' ')} htmlFor={id}>
      <span>{label}</span>
      <TextInput id={id} name={name} type={type} multiline={multiline} {...inputProps} />
    </label>
  )
}
