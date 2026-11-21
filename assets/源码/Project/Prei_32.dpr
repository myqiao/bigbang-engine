program Prei_32;

uses
  Forms,
  Rei_32 in 'REI_32.PAS' {Rei40_32};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_32, Rei40_32);
  Application.Run;
end.
